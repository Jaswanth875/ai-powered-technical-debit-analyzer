package com.techdebt.analyzer.dto;

import com.techdebt.analyzer.model.FileMetrics;

public class FileMetricsDTO {

    private String filePath;
    private int linesOfCode;
    private int numberOfClasses;
    private int numberOfMethods;
    private int maxCyclomaticComplexity;
    private double averageCyclomaticComplexity;
    private int maxNestingDepth;
    private double fileDebtScore;

    public static FileMetricsDTO from(FileMetrics m) {
        FileMetricsDTO dto = new FileMetricsDTO();
        dto.filePath = m.getFilePath();
        dto.linesOfCode = m.getLinesOfCode();
        dto.numberOfClasses = m.getNumberOfClasses();
        dto.numberOfMethods = m.getNumberOfMethods();
        dto.maxCyclomaticComplexity = m.getMaxCyclomaticComplexity();
        dto.averageCyclomaticComplexity = m.getAverageCyclomaticComplexity();
        dto.maxNestingDepth = m.getMaxNestingDepth();
        dto.fileDebtScore = m.getFileDebtScore();
        return dto;
    }

    // --- getters / setters ---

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
