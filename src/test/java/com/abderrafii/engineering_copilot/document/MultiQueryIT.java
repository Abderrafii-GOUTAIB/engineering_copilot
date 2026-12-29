package com.abderrafii.engineering_copilot.document;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.service.MultiQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MultiQueryIT {

    @Autowired
    private MultiQueryService service;

    @Test
    void shouldGenerateAlternativeQueries() {

        var original = new DocumentSearchRequest(
                "What is the payment retry limit?",
                5,
                0.53,
                "payment-integration.md"
        );

        var requests = service.generate(original);

        // The original request must always be preserved.
        assertEquals(original, requests.getFirst());

        // This example should produce useful alternatives.
        assertTrue(requests.size() >= 2);
        assertTrue(requests.size() <= 3);

        for (var request : requests) {

            System.out.println("Query: " + request.query());
            System.out.println("Source: " + request.source());

            assertEquals(original.source(), request.source());
            assertEquals(original.topK(), request.topK());

            assertEquals(
                    original.similarityThreshold(),
                    request.similarityThreshold()
            );
        }
    }
}