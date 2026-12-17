package com.abderrafii.engineering_copilot.requirement.model;

import com.abderrafii.engineering_copilot.ai.rag.model.SourceReference;
import java.util.List;

public record RequirementAnalysisResponse(
        RequirementAnalysis analysis,
        List<SourceReference> retrievedSources
) {
}