package com.abderrafii.engineering_copilot.document.model;

// Represents the retrieval strategy selected for one query.
public record RetrievalPlan(
        String strategy,
        QueryMode queryMode
) {

    public enum QueryMode {
        DIRECT,
        REWRITE,
        MULTI_QUERY
    }
}