package com.abderrafii.engineering_copilot.document.model;

import java.util.Map;

public record DocumentSearchResponse(
        String id,
        String content,
        Double score,
        Map<String, Object> metadata
) {}