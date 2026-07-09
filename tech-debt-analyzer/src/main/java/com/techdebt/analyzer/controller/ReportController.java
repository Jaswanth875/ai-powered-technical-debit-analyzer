package com.techdebt.analyzer.controller;

import com.techdebt.analyzer.exception.ResourceNotFoundException;
import com.techdebt.analyzer.model.AnalysisResult;
import com.techdebt.analyzer.repository.AnalysisResultRepository;
import com.techdebt.analyzer.service.ReportGeneratorService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analysis")
public class ReportController {

    private final AnalysisResultRepository repository;
    private final ReportGeneratorService reportGeneratorService;

    public ReportController(AnalysisResultRepository repository, ReportGeneratorService reportGeneratorService) {
        this.repository = repository;
        this.reportGeneratorService = reportGeneratorService;
    }

    @GetMapping(value = "/{id}/report", produces = "text/markdown")
    public ResponseEntity<String> downloadReport(@PathVariable Long id) {
        AnalysisResult result = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No analysis found with id " + id));
        String markdown = reportGeneratorService.generateMarkdown(result);

        String filename = "technical-debt-report-" + id + ".md";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/markdown"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(markdown);
    }
}
