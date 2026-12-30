package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static com.abderrafii.engineering_copilot.document.model.RetrievalPlan.QueryMode.*;

class AdaptiveRetrievalServiceTest {

    private final AdaptiveRetrievalService service =
            new AdaptiveRetrievalService();

    @Test
    void shouldSelectKeywordForExactLookup() {

        var plan = service.select(request(
                "Where is PaymentService.java?"
        ));

        assertEquals("KEYWORD", plan.strategy());
        assertEquals(DIRECT, plan.queryMode());
    }

    @Test
    void shouldSelectSemanticForConceptualQuestion() {

        var plan = service.select(request(
                "How does payment processing work?"
        ));

        assertEquals("SEMANTIC", plan.strategy());
        assertEquals(DIRECT, plan.queryMode());
    }

    @Test
    void shouldSelectMultiQueryForComplexQuestion() {

        var plan = service.select(request(
                "Compare duplicate message handling across services."
        ));

        assertEquals("HYBRID", plan.strategy());
        assertEquals(MULTI_QUERY, plan.queryMode());
    }

    @Test
    void shouldUseHybridByDefault() {

        var plan = service.select(request(
                "What is the payment retry limit?"
        ));

        assertEquals("HYBRID", plan.strategy());
        assertEquals(DIRECT, plan.queryMode());
    }

    private DocumentSearchRequest request(String query) {
        return new DocumentSearchRequest(
                query, 5, 0.53, null
        );
    }
}