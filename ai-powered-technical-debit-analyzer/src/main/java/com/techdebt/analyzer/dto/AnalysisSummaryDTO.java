package com.techdebt.analyzer.dto;

import com.techdebt.analyzer.model.AnalysisResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AnalysisSummaryDTO {

    private Long id;
    private String projectName;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private String status;
    private int totalFilesScanned;
    private int totalLinesOfCode;
    private double duplicationPercentage;
    private double debtScore;
    private String debtGrade;
    private double estimatedRemediationHours;
    private Map<String, Long> issueCountBySeverity;
    private Map<String, Long> issueCountByType;
    private String errorMessage;
    private List<DebtIssueDTO> topIssues;
    private List<FileMetricsDTO> worstFiles;

    public static AnalysisSummaryDTO from(AnalysisResult result) {
        AnalysisSummaryDTO dto = new AnalysisSummaryDTO();
        dto.id = result.getId();
        dto.projectName = result.getProjectName();
        dto.startedAt = result.getStartedAt();
        dto.completedAt = result.getCompletedAt();
        dto.status = result.getStatus() != null ? result.getStatus().name() : null;
        dto.totalFilesScanned = result.getTotalFilesScanned();
        dto.totalLinesOfCode = result.getTotalLinesOfCode();
        dto.duplicationPercentage = result.getDuplicationPercentage();
        dto.debtScore = result.getDebtScore();
        dto.debtGrade = gradeFor(result.getDebtScore());
        dto.estimatedRemediationHours = result.getEstimatedRemediationHours();
        dto.errorMessage = result.getErrorMessage();

        dto.issueCountBySeverity = result.getIssues().stream()
                .collect(Collectors.groupingBy(i -> i.getSeverity().name(), Collectors.counting()));
        dto.issueCountByType = result.getIssues().stream()
                .collect(Collectors.groupingBy(i -> i.getType().name(), Collectors.counting()));

        dto.topIssues = result.getIssues().stream()
                .sorted((a, b) -> Integer.compare(b.getSeverity().getWeight(), a.getSeverity().getWeight()))
                .limit(20)
                .map(DebtIssueDTO::from)
                .collect(Collectors.toList());

        dto.worstFiles = result.getFileMetrics().stream()
                .sorted((a, b) -> Double.compare(b.getFileDebtScore(), a.getFileDebtScore()))
                .limit(10)
                .map(FileMetricsDTO::from)
                .collect(Collectors.toList());

        return dto;
    }

    private static String gradeFor(double score) {
        if (score < 15) return "A";
        if (score < 30) return "B";
        if (score < 50) return "C";
        if (score < 70) return "D";
        return "F";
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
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

    public String getDebtGrade() {
        return debtGrade;
    }

    public void setDebtGrade(String debtGrade) {
        this.debtGrade = debtGrade;
    }

    public double getEstimatedRemediationHours() {
        return estimatedRemediationHours;
    }

    public void setEstimatedRemediationHours(double estimatedRemediationHours) {
        this.estimatedRemediationHours = estimatedRemediationHours;
    }

    public Map<String, Long> getIssueCountBySeverity() {
        return issueCountBySeverity;
    }

    public void setIssueCountBySeverity(Map<String, Long> issueCountBySeverity) {
        this.issueCountBySeverity = issueCountBySeverity;
    }

    public Map<String, Long> getIssueCountByType() {
        return issueCountByType;
    }

    public void setIssueCountByType(Map<String, Long> issueCountByType) {
        this.issueCountByType = issueCountByType;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public List<DebtIssueDTO> getTopIssues() {
        return topIssues;
    }

    public void setTopIssues(List<DebtIssueDTO> topIssues) {
        this.topIssues = topIssues;
    }

    public List<FileMetricsDTO> getWorstFiles() {
        return worstFiles;
    }

    public void setWorstFiles(List<FileMetricsDTO> worstFiles) {
        this.worstFiles = worstFiles;
    }
}
