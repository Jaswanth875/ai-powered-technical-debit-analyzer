package com.techdebt.analyzer.model;

public enum IssueSeverity {
    LOW(1),
    MEDIUM(3),
    HIGH(7),
    CRITICAL(12);

    private final int weight;

    IssueSeverity(int weight) {
        this.weight = weight;
    }

    /** Weight used when computing the aggregate debt score. */
    public int getWeight() {
        return weight;
    }
}
