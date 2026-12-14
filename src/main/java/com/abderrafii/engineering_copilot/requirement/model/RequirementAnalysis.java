package com.abderrafii.engineering_copilot.requirement.model;

import java.util.List;

public record RequirementAnalysis(
        String summary,
        List<String> functionalRequirements,
        List<String> technicalConsiderations,
        List<String> risks,
        List<String> clarificationQuestions
) {
}