package com.abderrafii.engineering_copilot.ai.rag.model;

import java.util.List;

public record RagContext(
        String content,
        List<SourceReference> sources
) {
}