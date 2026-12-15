package com.abderrafii.engineering_copilot.common.error;

public record ErrorResponse(
        int status,
        String code,
        String message
) {}