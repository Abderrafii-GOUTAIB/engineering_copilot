package com.abderrafii.engineering_copilot.ai.error;

public class AIException extends RuntimeException {

    private final AIFailureType failureType;

    public AIException(
            AIFailureType failureType,
            Throwable cause) {

        super("AI processing failed", cause);
        this.failureType = failureType;
    }

    public AIFailureType getFailureType() {
        return failureType;
    }
}