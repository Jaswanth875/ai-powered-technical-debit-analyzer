package com.techdebt.analyzer.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "analysis_results")
public class AnalysisResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String projectName;

    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    @Enumerated(EnumType.STRING)
    private AnalysisStatus status;

    private int totalFilesScanned;
    private int totalLinesOfCode;
    private double duplicationPercentage;

    /** 0-100 aggregate debt score. 0 = pristine, 100 = severe debt. */
    private double debtScore;

    /** Rough estimate of remediation effort, in developer-hours. */
    private double estimatedRemediationHours;

    private String errorMessage;

    @OneToMany(mappedBy = "analysisResult", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DebtIssue> issues = new ArrayList<>();

    @OneToMany(mappedBy = "analysisResult", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FileMetrics> fileMetrics = new ArrayList<>();

    public AnalysisResult() {
    }

    // --- getters / setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public AnalysisStatus getStatus() {
        return status;
    }

    public void setStatus(AnalysisStatus status) {
        this.status = status;
    }

    public int getTotalFilesScanned() {
        return totalFilesScanned;
    }

    public void setTotalFilesScanned(int totalFilesScanned) {
        this.totalFilesScanned = totalFilesScanned;
    }

    public int getTotalLinesOfCode() {
        return totalLinesOfCode;
    }

    public void setTotalLinesOfCode(int totalLinesOfCode) {
        this.totalLinesOfCode = totalLinesOfCode;
    }

    public double getDuplicationPercentage() {
        return duplicationPercentage;
    }

    public void setDuplicationPercentage(double duplicationPercentage) {
        this.duplicationPercentage = duplicationPercentage;
    }

    public double getDebtScore() {
        return debtScore;
    }

    public void setDebtScore(double debtScore) {
        this.debtScore = debtScore;
    }

    public double getEstimatedRemediationHours() {
        return estimatedRemediationHours;
    }

    public void setEstimatedRemediationHours(double estimatedRemediationHours) {
        this.estimatedRemediationHours = estimatedRemediationHours;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public List<DebtIssue> getIssues() {
        return issues;
    }

    public void setIssues(List<DebtIssue> issues) {
        this.issues = issues;
    }

    public List<FileMetrics> getFileMetrics() {
        return fileMetrics;
    }

    public void setFileMetrics(List<FileMetrics> fileMetrics) {
        this.fileMetrics = fileMetrics;
    }

    public void addIssue(DebtIssue issue) {
        issue.setAnalysisResult(this);
        this.issues.add(issue);
    }

    public void addFileMetrics(FileMetrics metrics) {
        metrics.setAnalysisResult(this);
        this.fileMetrics.add(metrics);
    }

    public enum AnalysisStatus {
        PENDING, RUNNING, COMPLETED, FAILED
    }
}
