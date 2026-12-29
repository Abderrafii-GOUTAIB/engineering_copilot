package com.abderrafii.engineering_copilot.document.model;

import java.util.List;

// Structured output containing alternative search queries.
public record QueryVariants(
        List<String> queries
) {}