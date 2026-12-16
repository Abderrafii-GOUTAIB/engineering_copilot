package com.abderrafii.engineering_copilot.document.model;

public record DocumentIngestionResponse(
        String filename,
        int chunksCreated,
        String status
) {}