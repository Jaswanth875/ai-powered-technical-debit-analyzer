package com.techdebt.analyzer.controller;

import com.techdebt.analyzer.dto.AnalysisSummaryDTO;
import com.techdebt.analyzer.dto.DebtIssueDTO;
import com.techdebt.analyzer.dto.GitHubScanRequest;
import com.techdebt.analyzer.exception.ResourceNotFoundException;
import com.techdebt.analyzer.model.AnalysisResult;
import com.techdebt.analyzer.model.DebtIssue;
import com.techdebt.analyzer.model.IssueSeverity;
import com.techdebt.analyzer.repository.AnalysisResultRepository;
import com.techdebt.analyzer.repository.DebtIssueRepository;
import com.techdebt.analyzer.service.CodeAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analysis")
@Tag(name = "Analysis", description = "Run and browse technical-debt scans")
public class AnalysisController {

    private final CodeAnalysisService analysisService;
    private final AnalysisResultRepository analysisResultRepository;
    private final DebtIssueRepository debtIssueRepository;

    public AnalysisController(CodeAnalysisService analysisService,
                               AnalysisResultRepository analysisResultRepository,
                               DebtIssueRepository debtIssueRepository) {
        this.analysisService = analysisService;
        this.analysisResultRepository = analysisResultRepository;
        this.debtIssueRepository = debtIssueRepository;
    }

    /**
     * Upload a zipped Java codebase and run a full technical-debt scan
     * synchronously. Returns the summary once the scan completes.
     *
     * curl -F "file=@myproject.zip" -F "projectName=My Project" \
     *      http://localhost:8080/api/analysis/upload
     */
    @Operation(summary = "Upload a zipped Java codebase and run a full technical-debt scan")
    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public ResponseEntity<AnalysisSummaryDTO> upload(@RequestParam("file") MultipartFile file,
                                                       @RequestParam(value = "projectName", required = false) String projectName) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty.");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".zip")) {
            throw new IllegalArgumentException("Only .zip archives of a Java codebase are supported.");
        }
        AnalysisResult result = analysisService.analyzeUploadedProject(file, projectName);
        return ResponseEntity.ok(AnalysisSummaryDTO.from(result));
    }

    /**
     * Scan a GitHub (or other git-compatible) repository directly by URL,
     * without needing to upload a zip. The repository is shallow-cloned,
     * scanned, and the temp workspace is deleted afterward.
     *
     * curl -X POST http://localhost:8080/api/analysis/github \
     *      -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
     *      -d '{"repoUrl":"https://github.com/owner/repo","branch":"main"}'
     */
    @Operation(summary = "Scan a GitHub repository by URL (shallow clone + full technical-debt scan)")
    @PostMapping("/github")
    public ResponseEntity<AnalysisSummaryDTO> scanGitHubRepo(@Valid @RequestBody GitHubScanRequest request) {
        AnalysisResult result = analysisService.analyzeGitHubProject(
                request.getRepoUrl(), request.getBranch(), request.getToken(), request.getProjectName());
        return ResponseEntity.ok(AnalysisSummaryDTO.from(result));
    }

    /** List all past analyses, most recent first. */
    @GetMapping
    public List<AnalysisSummaryDTO> listAll() {
        return analysisResultRepository.findAllByOrderByStartedAtDesc().stream()
                .map(AnalysisSummaryDTO::from)
                .collect(Collectors.toList());
    }

    /** Fetch the full summary (including top issues and worst files) for one analysis run. */
    @GetMapping("/{id}")
    public AnalysisSummaryDTO getOne(@PathVariable Long id) {
        AnalysisResult result = analysisResultRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No analysis found with id " + id));
        return AnalysisSummaryDTO.from(result);
    }

    /** Paginated, optionally severity-filtered issue listing for one analysis run. */
    @GetMapping("/{id}/issues")
    public Page<DebtIssueDTO> getIssues(@PathVariable Long id,
                                         @RequestParam(required = false) IssueSeverity severity,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "25") int size) {
        if (!analysisResultRepository.existsById(id)) {
            throw new ResourceNotFoundException("No analysis found with id " + id);
        }
        Page<DebtIssue> issues = severity != null
                ? debtIssueRepository.findByAnalysisResultIdAndSeverity(id, severity, PageRequest.of(page, size))
                : debtIssueRepository.findByAnalysisResultId(id, PageRequest.of(page, size));
        return issues.map(DebtIssueDTO::from);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!analysisResultRepository.existsById(id)) {
            throw new ResourceNotFoundException("No analysis found with id " + id);
        }
        analysisResultRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
