package com.techdebt.analyzer.model;

import jakarta.persistence.*;

@Entity
@Table(name = "debt_issues")
public class DebtIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "analysis_result_id")
    private AnalysisResult analysisResult;

    private String filePath;
    private String className;
    private String memberName;
    private int lineNumber;

    @Enumerated(EnumType.STRING)
    private IssueType type;

    @Enumerated(EnumType.STRING)
    private IssueSeverity severity;

    @Column(length = 2000)
    private String description;

    @Column(length = 2000)
    private String recommendation;

    /** Rough effort estimate to fix this single issue, in hours. */
    private double estimatedFixHours;

    public DebtIssue() {
    }

    public DebtIssue(String filePath, String className, String memberName, int lineNumber,
                      IssueType type, IssueSeverity severity, String description,
                      String recommendation, double estimatedFixHours) {
        this.filePath = filePath;
        this.className = className;
        this.memberName = memberName;
        this.lineNumber = lineNumber;
        this.type = type;
        this.severity = severity;
        this.description = description;
        this.recommendation = recommendation;
        this.estimatedFixHours = estimatedFixHours;
    }

    // --- getters / setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AnalysisResult getAnalysisResult() {
        return analysisResult;
    }

    public void setAnalysisResult(AnalysisResult analysisResult) {
        this.analysisResult = analysisResult;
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
