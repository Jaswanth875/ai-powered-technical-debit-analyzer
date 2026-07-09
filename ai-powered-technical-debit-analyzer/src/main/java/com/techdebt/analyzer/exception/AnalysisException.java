package com.techdebt.analyzer.exception;

/** Thrown when a codebase scan cannot be completed (bad upload, parse failure, IO error). */
public class AnalysisException extends RuntimeException {

    public AnalysisException(String message) {
        super(message);
    }

    public AnalysisException(String message, Throwable cause) {
        super(message, cause);
    }
}
