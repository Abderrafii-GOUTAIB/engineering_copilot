package com.abderrafii.engineering_copilot.requirement.model;

import jakarta.validation.constraints.NotBlank;

public record RequirementRequest(
        @NotBlank String requirement
) {
}