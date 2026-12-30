package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.model.RetrievalPlan;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.regex.Pattern;

import static com.abderrafii.engineering_copilot.document.model.RetrievalPlan.QueryMode.*;

@Service
public class AdaptiveRetrievalService {

    // Detect explicit technical identifiers.
    private static final Pattern TECHNICAL_IDENTIFIER =
            Pattern.compile(
                    "`[^`]+`"
                            + "|\\b[\\w.$-]+\\.(?:java|md|xml|yml|yaml|json|properties)\\b"
                            + "|\\b[A-Z][A-Za-z0-9_$]*(?:Service|Controller|Repository|Exception|Config)\\b"
            );

    // Detect queries involving comparison or relationships.
    private static final Pattern COMPLEX_QUERY =
            Pattern.compile(
                    "\\b(compare|contrast|difference between|impact of"
                            + "|across services|relationship between)\\b"
            );

    public RetrievalPlan select(DocumentSearchRequest request) {

        String original = request.query();

        if (original == null || original.isBlank()) {
            return new RetrievalPlan("HYBRID", DIRECT);
        }

        String query = original.trim()
                .toLowerCase(Locale.ROOT);

        // Rule 1: Exact technical lookup.
        boolean lookup =
                query.startsWith("where ")
                        || query.startsWith("find ")
                        || query.startsWith("locate ");

        if (lookup
                && TECHNICAL_IDENTIFIER.matcher(original).find()) {

            return new RetrievalPlan("KEYWORD", DIRECT);
        }

        // Rule 2: Complex or comparative question.
        // Generate multiple search formulations.
        if (COMPLEX_QUERY.matcher(query).find()) {

            return new RetrievalPlan("HYBRID", MULTI_QUERY);
        }

        // Rule 3: Conceptual question.
        if (query.startsWith("why ")
                || query.startsWith("how does ")
                || query.startsWith("how do ")
                || query.startsWith("explain ")
                || query.startsWith("what happens ")) {

            return new RetrievalPlan("SEMANTIC", DIRECT);
        }

        // Rule 4: Conservative default.
        return new RetrievalPlan("HYBRID", DIRECT);
    }
}