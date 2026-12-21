package com.abderrafii.engineering_copilot.ai.rag.evaluation;

import java.util.List;

public record RetrievalEvaluationCase(
        String id,
        String query,
        String type,
        String expectedAnswer,
        List<EvidenceGroup> requiredEvidence,
        String originalQuestion,
        String paperId,
        String annotationId
) {

    public record EvidenceGroup(
            List<Evidence> alternatives
    ) {}

    public record Evidence(
            String source,
            String section,
            String text
    ) {}
}