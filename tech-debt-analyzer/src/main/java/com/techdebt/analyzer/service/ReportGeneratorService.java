package com.techdebt.analyzer.service;

import com.techdebt.analyzer.model.AnalysisResult;
import com.techdebt.analyzer.model.DebtIssue;
import com.techdebt.analyzer.model.FileMetrics;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportGeneratorService {

    public String generateMarkdown(AnalysisResult result) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Technical Debt Report: ").append(result.getProjectName()).append("\n\n");
        sb.append("- **Status:** ").append(result.getStatus()).append("\n");
        sb.append("- **Scanned:** ").append(result.getStartedAt()).append(" → ").append(result.getCompletedAt()).append("\n");
        sb.append("- **Files scanned:** ").append(result.getTotalFilesScanned()).append("\n");
        sb.append("- **Lines of code:** ").append(result.getTotalLinesOfCode()).append("\n");
        sb.append("- **Duplication:** ").append(result.getDuplicationPercentage()).append("%\n");
        sb.append("- **Debt score:** ").append(result.getDebtScore()).append(" / 100\n");
        sb.append("- **Estimated remediation effort:** ").append(result.getEstimatedRemediationHours()).append(" hours\n\n");

        if (result.getErrorMessage() != null) {
            sb.append("> **Error:** ").append(result.getErrorMessage()).append("\n\n");
        }

        Map<String, Long> bySeverity = result.getIssues().stream()
                .collect(Collectors.groupingBy(i -> i.getSeverity().name(), Collectors.counting()));
        sb.append("## Issue counts by severity\n\n");
        for (String sev : List.of("CRITICAL", "HIGH", "MEDIUM", "LOW")) {
            sb.append("- ").append(sev).append(": ").append(bySeverity.getOrDefault(sev, 0L)).append("\n");
        }
        sb.append("\n");

        sb.append("## Worst files\n\n");
        sb.append("| File | Debt score | LOC | Max complexity | Max nesting |\n");
        sb.append("|---|---|---|---|---|\n");
        result.getFileMetrics().stream()
                .sorted(Comparator.comparingDouble(FileMetrics::getFileDebtScore).reversed())
                .limit(15)
                .forEach(m -> sb.append("| ").append(m.getFilePath())
                        .append(" | ").append(m.getFileDebtScore())
                        .append(" | ").append(m.getLinesOfCode())
                        .append(" | ").append(m.getMaxCyclomaticComplexity())
                        .append(" | ").append(m.getMaxNestingDepth())
                        .append(" |\n"));
        sb.append("\n");

        sb.append("## Top findings\n\n");
        result.getIssues().stream()
                .sorted(Comparator.comparingInt((DebtIssue i) -> i.getSeverity().getWeight()).reversed())
                .limit(30)
                .forEach(issue -> {
                    sb.append("### [").append(issue.getSeverity()).append("] ").append(issue.getType())
                            .append(" — ").append(issue.getFilePath());
                    if (issue.getLineNumber() > 0) {
                        sb.append(":").append(issue.getLineNumber());
                    }
                    sb.append("\n\n");
                    sb.append(issue.getDescription()).append("\n\n");
                    sb.append("**Recommendation:** ").append(issue.getRecommendation()).append("\n\n");
                });

        return sb.toString();
    }
}
