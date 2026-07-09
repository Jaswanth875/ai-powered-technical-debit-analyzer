package com.techdebt.analyzer.dto;

import com.techdebt.analyzer.model.DebtIssue;
import com.techdebt.analyzer.model.IssueSeverity;
import com.techdebt.analyzer.model.IssueType;

public class DebtIssueDTO {

    private Long id;
    private String filePath;
    private String className;
    private String memberName;
    private int lineNumber;
    private IssueType type;
    private IssueSeverity severity;
    private String description;
    private String recommendation;
    private double estimatedFixHours;

    public static DebtIssueDTO from(DebtIssue issue) {
        DebtIssueDTO dto = new DebtIssueDTO();
        dto.id = issue.getId();
        dto.filePath = issue.getFilePath();
        dto.className = issue.getClassName();
        dto.memberName = issue.getMemberName();
        dto.lineNumber = issue.getLineNumber();
        dto.type = issue.getType();
        dto.severity = issue.getSeverity();
        dto.description = issue.getDescription();
        dto.recommendation = issue.getRecommendation();
        dto.estimatedFixHours = issue.getEstimatedFixHours();
        return dto;
    }

    // --- getters / setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getMemberName() {
        return memberName;
    }

    public void setMemberName(String memberName) {
        this.memberName = memberName;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public IssueType getType() {
        return type;
    }

    public void setType(IssueType type) {
        this.type = type;
    }

    public IssueSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(IssueSeverity severity) {
        this.severity = severity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }

    public double getEstimatedFixHours() {
        return estimatedFixHours;
    }

    public void setEstimatedFixHours(double estimatedFixHours) {
        this.estimatedFixHours = estimatedFixHours;
    }
}
