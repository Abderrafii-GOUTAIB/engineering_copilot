package com.abderrafii.engineering_copilot.document.model;

import jakarta.validation.constraints.*;

public record DocumentSearchRequest(

        @NotBlank
        String query,

        @NotNull
        @Min(1)
        @Max(20)
        Integer topK,

        @NotNull
        @DecimalMin("0.0")
        @DecimalMax("1.0")
        Double similarityThreshold,

        String source

) {}