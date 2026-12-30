package com.abderrafii.engineering_copilot.document;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.service.LlmAdaptiveRetrievalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        properties = "copilot.retrieval.adaptive-fail-fast=true"
)
class LlmAdaptiveRetrievalIT {

    @Autowired
    private LlmAdaptiveRetrievalService service;

    @Test
    void shouldSelectValidRetrievalPlans() {

        var queries = new String[] {
                "Where is PaymentService.java?",
                "How does payment processing work?",
                "Is the ACID principles are respected?",
                "Compare message handling across services."
        };

        for (String query : queries) {

            var request = new DocumentSearchRequest(
                    query, 5, 0.53, null
            );

            var plan = service.select(request);

            System.out.println("\nQuery: " + query);
            System.out.println("Plan: " + plan);

            // Validate the router's available capabilities.
            assertTrue(Set.of(
                    "SEMANTIC",
                    "KEYWORD",
                    "HYBRID"
            ).contains(plan.strategy()));

            assertNotNull(plan.queryMode());
        }
    }
}