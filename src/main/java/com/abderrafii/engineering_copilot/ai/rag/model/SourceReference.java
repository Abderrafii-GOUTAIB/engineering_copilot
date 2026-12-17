package com.abderrafii.engineering_copilot.ai.rag.model;

public record SourceReference(
        String chunkId,
        String source,
        Integer chunkIndex,
        Double score
) {
}