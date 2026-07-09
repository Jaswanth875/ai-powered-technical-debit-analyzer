package com.techdebt.analyzer.model;

import jakarta.persistence.*;

@Entity
@Table(name = "file_metrics")
public class FileMetrics {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "analysis_result_id")
    private AnalysisResult analysisResult;

    private String filePath;
    private int linesOfCode;
    private int numberOfClasses;
    private int numberOfMethods;
    private int maxCyclomaticComplexity;
    private double averageCyclomaticComplexity;
    private int maxNestingDepth;
    private double fileDebtScore;

    public FileMetrics() {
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

    public int getLinesOfCode() {
        return linesOfCode;
    }

    public void setLinesOfCode(int linesOfCode) {
        this.linesOfCode = linesOfCode;
    }

    public int getNumberOfClasses() {
        return numberOfClasses;
    }

    public void setNumberOfClasses(int numberOfClasses) {
        this.numberOfClasses = numberOfClasses;
    }

    public int getNumberOfMethods() {
        return numberOfMethods;
    }

    public void setNumberOfMethods(int numberOfMethods) {
        this.numberOfMethods = numberOfMethods;
    }

    public int getMaxCyclomaticComplexity() {
        return maxCyclomaticComplexity;
    }

    public void setMaxCyclomaticComplexity(int maxCyclomaticComplexity) {
        this.maxCyclomaticComplexity = maxCyclomaticComplexity;
    }

    public double getAverageCyclomaticComplexity() {
        return averageCyclomaticComplexity;
    }

    public void setAverageCyclomaticComplexity(double averageCyclomaticComplexity) {
        this.averageCyclomaticComplexity = averageCyclomaticComplexity;
    }

    public int getMaxNestingDepth() {
        return maxNestingDepth;
    }

    public void setMaxNestingDepth(int maxNestingDepth) {
        this.maxNestingDepth = maxNestingDepth;
    }

    public double getFileDebtScore() {
        return fileDebtScore;
    }

    public void setFileDebtScore(double fileDebtScore) {
        this.fileDebtScore = fileDebtScore;
    }
}
