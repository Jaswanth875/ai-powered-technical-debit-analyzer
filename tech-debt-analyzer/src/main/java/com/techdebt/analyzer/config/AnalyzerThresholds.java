package com.techdebt.analyzer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "analyzer.thresholds")
public class AnalyzerThresholds {

    private int longMethodLines = 50;
    private int godClassLines = 500;
    private int maxParameters = 5;
    private int maxCyclomaticComplexity = 10;
    private int maxNestingDepth = 4;
    private int duplicationBlockLines = 6;

    public int getLongMethodLines() {
        return longMethodLines;
    }

    public void setLongMethodLines(int longMethodLines) {
        this.longMethodLines = longMethodLines;
    }

    public int getGodClassLines() {
        return godClassLines;
    }

    public void setGodClassLines(int godClassLines) {
        this.godClassLines = godClassLines;
    }

    public int getMaxParameters() {
        return maxParameters;
    }

    public void setMaxParameters(int maxParameters) {
        this.maxParameters = maxParameters;
    }

    public int getMaxCyclomaticComplexity() {
        return maxCyclomaticComplexity;
    }

    public void setMaxCyclomaticComplexity(int maxCyclomaticComplexity) {
        this.maxCyclomaticComplexity = maxCyclomaticComplexity;
    }

    public int getMaxNestingDepth() {
        return maxNestingDepth;
    }

    public void setMaxNestingDepth(int maxNestingDepth) {
        this.maxNestingDepth = maxNestingDepth;
    }

    public int getDuplicationBlockLines() {
        return duplicationBlockLines;
    }

    public void setDuplicationBlockLines(int duplicationBlockLines) {
        this.duplicationBlockLines = duplicationBlockLines;
    }
}
