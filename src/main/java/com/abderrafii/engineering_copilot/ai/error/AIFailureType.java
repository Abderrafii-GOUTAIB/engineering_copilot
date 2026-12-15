package com.abderrafii.engineering_copilot.ai.error;

public enum AIFailureType {
    TRANSIENT,
    NON_RETRYABLE,
    INVALID_OUTPUT,
    TIMEOUT,
    UNKNOWN
}
