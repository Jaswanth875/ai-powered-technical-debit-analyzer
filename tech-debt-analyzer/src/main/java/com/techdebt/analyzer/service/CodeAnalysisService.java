package com.techdebt.analyzer.service;

import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.comments.Comment;
import com.github.javaparser.ast.stmt.CatchClause;
import com.techdebt.analyzer.config.AnalyzerThresholds;
import com.techdebt.analyzer.config.OllamaProperties;
import com.techdebt.analyzer.exception.AnalysisException;
import com.techdebt.analyzer.model.*;
import com.techdebt.analyzer.repository.AnalysisResultRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Orchestrates a full technical-debt scan of an uploaded Java codebase:
 *
 *  1. Extract the uploaded zip to a temp workspace.
 *  2. Parse every .java file with JavaParser.
 *  3. Compute per-method complexity/nesting and per-file metrics.
 *  4. Detect code smells (long methods, god classes, too many params,
 *     deep nesting, empty catch blocks, TODO/FIXME, missing Javadoc).
 *  5. Detect cross-file code duplication.
 *  6. Check build files for risky/outdated dependencies.
 *  7. Optionally enrich the riskiest files with an AI (Claude) semantic
 *     review.
 *  8. Score everything and persist the result.
 */
@Service
public class CodeAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(CodeAnalysisService.class);
    private static final Pattern TODO_PATTERN = Pattern.compile("\\b(TODO|FIXME|HACK)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MAGIC_NUMBER_PATTERN = Pattern.compile("(?<![\\w.])(?<!0x)\\b(?!0\\b|1\\b)\\d{2,}\\b");

    private final AnalyzerThresholds thresholds;
    private final OllamaProperties ollamaProperties;
    private final ComplexityCalculatorService complexityService;
    private final DuplicationDetectorService duplicationService;
    private final DependencyCheckService dependencyCheckService;
    private final AIInsightService aiInsightService;
    private final ScoringService scoringService;
    private final ProjectExtractionService extractionService;
    private final GitHubRepositoryService gitHubRepositoryService;
    private final AnalysisResultRepository repository;

    public CodeAnalysisService(AnalyzerThresholds thresholds,
                                OllamaProperties ollamaProperties,
                                ComplexityCalculatorService complexityService,
                                DuplicationDetectorService duplicationService,
                                DependencyCheckService dependencyCheckService,
                                AIInsightService aiInsightService,
                                ScoringService scoringService,
                                ProjectExtractionService extractionService,
                                GitHubRepositoryService gitHubRepositoryService,
                                AnalysisResultRepository repository) {
        this.thresholds = thresholds;
        this.ollamaProperties = ollamaProperties;
        this.complexityService = complexityService;
        this.duplicationService = duplicationService;
        this.dependencyCheckService = dependencyCheckService;
        this.aiInsightService = aiInsightService;
        this.scoringService = scoringService;
        this.extractionService = extractionService;
        this.gitHubRepositoryService = gitHubRepositoryService;
        this.repository = repository;
    }

    @Transactional
    public AnalysisResult analyzeUploadedProject(MultipartFile zipFile, String projectName) {
        String resolvedName = projectName != null && !projectName.isBlank() ? projectName : zipFile.getOriginalFilename();
        return runToCompletion(resolvedName, () -> extractionService.extract(zipFile));
    }

    /**
     * Shallow-clones a GitHub (or other git-compatible) repository and runs
     * the exact same technical-debt scan used for zip uploads.
     */
    @Transactional
    public AnalysisResult analyzeGitHubProject(String repoUrl, String branch, String token, String projectName) {
        String resolvedName = projectName != null && !projectName.isBlank() ? projectName : repoUrl;
        return runToCompletion(resolvedName, () -> gitHubRepositoryService.clone(repoUrl, branch, token));
    }

    /** Shared orchestration for "get a project root somehow, analyze it, persist the result, clean up". */
    private AnalysisResult runToCompletion(String projectName, java.util.function.Supplier<Path> sourceProvider) {
        AnalysisResult result = new AnalysisResult();
        result.setProjectName(projectName);
        result.setStartedAt(LocalDateTime.now());
        result.setStatus(AnalysisResult.AnalysisStatus.RUNNING);
        result = repository.save(result);

        Path projectRoot = null;
        try {
            projectRoot = sourceProvider.get();
            runAnalysis(result, projectRoot);
            result.setStatus(AnalysisResult.AnalysisStatus.COMPLETED);
        } catch (Exception e) {
            log.error("Analysis failed for project {}", result.getProjectName(), e);
            result.setStatus(AnalysisResult.AnalysisStatus.FAILED);
            result.setErrorMessage(e.getMessage());
        } finally {
            result.setCompletedAt(LocalDateTime.now());
            if (projectRoot != null) {
                extractionService.cleanup(projectRoot);
            }
        }
        return repository.save(result);
    }

    private void runAnalysis(AnalysisResult result, Path projectRoot) throws IOException {
        List<Path> javaFiles;
        try (var walk = Files.walk(projectRoot)) {
            javaFiles = walk.filter(p -> p.toString().endsWith(".java") && Files.isRegularFile(p))
                    .collect(Collectors.toList());
        }

        if (javaFiles.isEmpty()) {
            throw new AnalysisException("No .java files found in the uploaded archive.");
        }

        List<DebtIssue> allIssues = new ArrayList<>();
        Map<String, List<String>> normalizedLinesByFile = new LinkedHashMap<>();
        int totalLoc = 0;

        // Track file-level debt scores as we go so we can rank the riskiest files for AI review.
        Map<String, Double> fileRiskScore = new LinkedHashMap<>();
        Map<String, FileMetrics> fileMetricsMap = new LinkedHashMap<>();
        Map<String, String> sourceByFile = new LinkedHashMap<>();

        for (Path file : javaFiles) {
            String relativePath = projectRoot.relativize(file).toString();
            String source;
            try {
                source = Files.readString(file);
            } catch (IOException e) {
                log.warn("Skipping unreadable file {}: {}", relativePath, e.getMessage());
                continue;
            }
            sourceByFile.put(relativePath, source);

            List<String> lines = Arrays.asList(source.split("\n", -1));
            totalLoc += (int) lines.stream().filter(l -> !l.isBlank()).count();
            normalizedLinesByFile.put(relativePath, normalize(lines));

            ParseResult<CompilationUnit> parseResult;
            try {
                parseResult = new com.github.javaparser.JavaParser().parse(source);
            } catch (Exception e) {
                log.warn("Failed to parse {}: {}", relativePath, e.getMessage());
                continue;
            }
            if (parseResult.getResult().isEmpty()) {
                continue;
            }
            CompilationUnit cu = parseResult.getResult().get();

            List<DebtIssue> fileIssues = new ArrayList<>();
            FileMetrics metrics = analyzeCompilationUnit(cu, relativePath, lines, fileIssues);
            fileMetricsMap.put(relativePath, metrics);
            allIssues.addAll(fileIssues);

            double risk = fileIssues.stream().mapToDouble(i -> i.getSeverity().getWeight()).sum();
            fileRiskScore.put(relativePath, risk);
        }

        // Cross-file duplication.
        DuplicationDetectorService.DuplicationReport dupReport = duplicationService.detect(normalizedLinesByFile);
        for (DuplicationDetectorService.DuplicateBlock block : dupReport.duplicateBlocks) {
            var first = block.occurrences.get(0);
            String others = block.occurrences.stream()
                    .skip(1)
                    .map(o -> o.file + ":" + o.startLine)
                    .distinct()
                    .collect(Collectors.joining(", "));
            if (others.isBlank()) continue;
            allIssues.add(new DebtIssue(
                    first.file, null, null, first.startLine,
                    IssueType.DUPLICATE_CODE, IssueSeverity.MEDIUM,
                    "A " + block.blockSize + "-line block duplicates code also found at: " + others + ".",
                    "Extract the shared logic into a common method, utility class, or superclass.",
                    2.0));
        }

        // Dependency / build-file checks.
        allIssues.addAll(dependencyCheckService.scan(projectRoot));

        // AI semantic review of the riskiest files (bounded to avoid runaway cost/latency).
        if (aiInsightService.isEnabled()) {
            List<String> riskiest = fileRiskScore.entrySet().stream()
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                    .limit(ollamaProperties.getMaxFilesPerRun())
                    .map(Map.Entry::getKey)
                    .toList();
            for (String path : riskiest) {
                String source = sourceByFile.get(path);
                if (source == null) continue;
                List<DebtIssue> aiIssues = aiInsightService.reviewFile(path, source);
                allIssues.addAll(aiIssues);
            }
        }

        // Persist everything onto the result.
        for (DebtIssue issue : allIssues) {
            result.addIssue(issue);
        }
        for (FileMetrics metrics : fileMetricsMap.values()) {
            result.addFileMetrics(metrics);
        }

        result.setTotalFilesScanned(javaFiles.size());
        result.setTotalLinesOfCode(totalLoc);
        result.setDuplicationPercentage(Math.round(dupReport.duplicationPercentage * 10.0) / 10.0);
        result.setDebtScore(scoringService.computeDebtScore(allIssues, totalLoc, dupReport.duplicationPercentage));
        result.setEstimatedRemediationHours(scoringService.computeRemediationHours(allIssues));

        // Fill in per-file debt scores now that we know the full issue list.
        Map<String, List<DebtIssue>> issuesByFile = allIssues.stream()
                .collect(Collectors.groupingBy(DebtIssue::getFilePath));
        for (FileMetrics metrics : fileMetricsMap.values()) {
            List<DebtIssue> forFile = issuesByFile.getOrDefault(metrics.getFilePath(), List.of());
            double weighted = forFile.stream().mapToDouble(i -> i.getSeverity().getWeight()).sum();
            metrics.setFileDebtScore(Math.round(weighted * 10.0) / 10.0);
        }
    }

    private FileMetrics analyzeCompilationUnit(CompilationUnit cu, String relativePath, List<String> rawLines,
                                                List<DebtIssue> issuesOut) {
        FileMetrics metrics = new FileMetrics();
        metrics.setFilePath(relativePath);
        metrics.setLinesOfCode((int) rawLines.stream().filter(l -> !l.isBlank()).count());

        List<ClassOrInterfaceDeclaration> classes = cu.findAll(ClassOrInterfaceDeclaration.class);
        metrics.setNumberOfClasses(classes.size());

        for (ClassOrInterfaceDeclaration clazz : classes) {
            checkGodClass(clazz, relativePath, issuesOut);
            checkMissingJavadoc(clazz, relativePath, issuesOut);
        }

        List<MethodDeclaration> methods = cu.findAll(MethodDeclaration.class);
        metrics.setNumberOfMethods(methods.size());

        int maxComplexity = 0;
        int maxNesting = 0;
        double totalComplexity = 0;

        for (MethodDeclaration method : methods) {
            ComplexityCalculatorService.ComplexityResult complexityResult = complexityService.analyze(method);
            maxComplexity = Math.max(maxComplexity, complexityResult.cyclomaticComplexity);
            maxNesting = Math.max(maxNesting, complexityResult.maxNestingDepth);
            totalComplexity += complexityResult.cyclomaticComplexity;

            String className = method.findAncestor(ClassOrInterfaceDeclaration.class)
                    .map(ClassOrInterfaceDeclaration::getNameAsString).orElse(null);
            int line = method.getBegin().map(p -> p.line).orElse(0);

            checkLongMethod(method, relativePath, className, line, issuesOut);
            checkTooManyParameters(method, relativePath, className, line, issuesOut);
            checkHighComplexity(method, complexityResult, relativePath, className, line, issuesOut);
            checkDeepNesting(method, complexityResult, relativePath, className, line, issuesOut);
        }

        checkEmptyCatchBlocks(cu, relativePath, issuesOut);
        checkTodoComments(cu, relativePath, issuesOut);

        metrics.setMaxCyclomaticComplexity(maxComplexity);
        metrics.setAverageCyclomaticComplexity(methods.isEmpty() ? 0 : Math.round((totalComplexity / methods.size()) * 10.0) / 10.0);
        metrics.setMaxNestingDepth(maxNesting);
        return metrics;
    }

    // --- individual smell checks ---

    private void checkLongMethod(MethodDeclaration method, String filePath, String className, int line, List<DebtIssue> out) {
        int methodLines = method.getRange().map(r -> r.getLineCount()).orElse(0);
        if (methodLines > thresholds.getLongMethodLines()) {
            out.add(new DebtIssue(
                    filePath, className, method.getNameAsString(), line,
                    IssueType.LONG_METHOD, methodLines > thresholds.getLongMethodLines() * 2 ? IssueSeverity.HIGH : IssueSeverity.MEDIUM,
                    "Method '" + method.getNameAsString() + "' is " + methodLines + " lines long (threshold: " + thresholds.getLongMethodLines() + ").",
                    "Break this method into smaller, single-purpose private methods or extract a collaborator class.",
                    methodLines / 25.0));
        }
    }

    private void checkGodClass(ClassOrInterfaceDeclaration clazz, String filePath, List<DebtIssue> out) {
        int classLines = clazz.getRange().map(r -> r.getLineCount()).orElse(0);
        if (classLines > thresholds.getGodClassLines()) {
            int line = clazz.getBegin().map(p -> p.line).orElse(0);
            out.add(new DebtIssue(
                    filePath, clazz.getNameAsString(), null, line,
                    IssueType.GOD_CLASS, IssueSeverity.HIGH,
                    "Class '" + clazz.getNameAsString() + "' is " + classLines + " lines long (threshold: " + thresholds.getGodClassLines() + "), suggesting it has too many responsibilities.",
                    "Apply Single Responsibility Principle: split into smaller collaborating classes.",
                    classLines / 100.0));
        }
    }

    private void checkTooManyParameters(MethodDeclaration method, String filePath, String className, int line, List<DebtIssue> out) {
        int paramCount = method.getParameters().size();
        if (paramCount > thresholds.getMaxParameters()) {
            out.add(new DebtIssue(
                    filePath, className, method.getNameAsString(), line,
                    IssueType.TOO_MANY_PARAMETERS, IssueSeverity.MEDIUM,
                    "Method '" + method.getNameAsString() + "' takes " + paramCount + " parameters (threshold: " + thresholds.getMaxParameters() + ").",
                    "Group related parameters into a parameter object / builder / DTO.",
                    1.0));
        }
    }

    private void checkHighComplexity(MethodDeclaration method, ComplexityCalculatorService.ComplexityResult complexity,
                                      String filePath, String className, int line, List<DebtIssue> out) {
        if (complexity.cyclomaticComplexity > thresholds.getMaxCyclomaticComplexity()) {
            IssueSeverity severity = complexity.cyclomaticComplexity > thresholds.getMaxCyclomaticComplexity() * 2
                    ? IssueSeverity.CRITICAL : IssueSeverity.HIGH;
            out.add(new DebtIssue(
                    filePath, className, method.getNameAsString(), line,
                    IssueType.HIGH_CYCLOMATIC_COMPLEXITY, severity,
                    "Method '" + method.getNameAsString() + "' has cyclomatic complexity " + complexity.cyclomaticComplexity +
                            " (threshold: " + thresholds.getMaxCyclomaticComplexity() + "), making it hard to test and reason about.",
                    "Simplify branching logic; consider strategy/polymorphism, guard clauses, or splitting the method.",
                    complexity.cyclomaticComplexity / 4.0));
        }
    }

    private void checkDeepNesting(MethodDeclaration method, ComplexityCalculatorService.ComplexityResult complexity,
                                   String filePath, String className, int line, List<DebtIssue> out) {
        if (complexity.maxNestingDepth > thresholds.getMaxNestingDepth()) {
            out.add(new DebtIssue(
                    filePath, className, method.getNameAsString(), line,
                    IssueType.DEEP_NESTING, IssueSeverity.MEDIUM,
                    "Method '" + method.getNameAsString() + "' nests control structures " + complexity.maxNestingDepth +
                            " levels deep (threshold: " + thresholds.getMaxNestingDepth() + ").",
                    "Use early returns/guard clauses, or extract nested blocks into their own methods.",
                    1.5));
        }
    }

    private void checkEmptyCatchBlocks(CompilationUnit cu, String filePath, List<DebtIssue> out) {
        for (CatchClause clause : cu.findAll(CatchClause.class)) {
            if (clause.getBody().getStatements().isEmpty()) {
                String className = clause.findAncestor(ClassOrInterfaceDeclaration.class)
                        .map(ClassOrInterfaceDeclaration::getNameAsString).orElse(null);
                int line = clause.getBegin().map(p -> p.line).orElse(0);
                out.add(new DebtIssue(
                        filePath, className, null, line,
                        IssueType.EMPTY_CATCH_BLOCK, IssueSeverity.HIGH,
                        "Empty catch block for " + clause.getParameter().getType() + " silently swallows exceptions.",
                        "At minimum log the exception; ideally handle it or rethrow a meaningful exception.",
                        0.5));
            }
        }
    }

    private void checkMissingJavadoc(ClassOrInterfaceDeclaration clazz, String filePath, List<DebtIssue> out) {
        if (clazz.isPublic() && clazz.getJavadocComment().isEmpty()) {
            int line = clazz.getBegin().map(p -> p.line).orElse(0);
            out.add(new DebtIssue(
                    filePath, clazz.getNameAsString(), null, line,
                    IssueType.MISSING_JAVADOC, IssueSeverity.LOW,
                    "Public class '" + clazz.getNameAsString() + "' has no class-level Javadoc.",
                    "Add a short Javadoc summary explaining the class's responsibility.",
                    0.25));
        }
    }

    private void checkTodoComments(CompilationUnit cu, String filePath, List<DebtIssue> out) {
        for (Comment comment : cu.getAllContainedComments()) {
            String text = comment.getContent();
            if (TODO_PATTERN.matcher(text).find()) {
                int line = comment.getBegin().map(p -> p.line).orElse(0);
                out.add(new DebtIssue(
                        filePath, null, null, line,
                        IssueType.TODO_FIXME_COMMENT, IssueSeverity.LOW,
                        "Unresolved TODO/FIXME/HACK comment found: \"" + text.strip().replaceAll("\\s+", " ") + "\".",
                        "Resolve the marked work or file a tracked ticket and reference it in the comment.",
                        0.5));
            }
        }
    }

    // --- helpers ---

    /** Strips whitespace and single-line comments for duplicate-block hashing. */
    private List<String> normalize(List<String> lines) {
        return lines.stream()
                .map(l -> l.replaceAll("//.*$", "").strip())
                .collect(Collectors.toList());
    }
}
