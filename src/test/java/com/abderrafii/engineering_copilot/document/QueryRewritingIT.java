package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class QueryRewritingIT {

    @Autowired
    private QueryRewritingService service;

    @Test
    void shouldRewriteNaturalQuestions() {

        var queries = new String[] {
                "is the ACID principles are respected",
                "what happens if payment fails",
                "how we handle duplicate messages"
        };

        for (String query : queries) {

            var request = new DocumentSearchRequest(
                    query,
                    5,
                    0.53,
                    null
            );

            var rewritten = service.rewrite(request);

            System.out.println("\nOriginal: " + query);
            System.out.println("Rewritten: " + rewritten.query());

            assertNotNull(rewritten.query());
            assertFalse(rewritten.query().isBlank());

            // Verify preservation of retrieval settings.
            assertEquals(request.source(), rewritten.source());
            assertEquals(request.topK(), rewritten.topK());
            assertEquals(
                    request.similarityThreshold(),
                    rewritten.similarityThreshold()
            );

            // The original request remains unchanged.
            assertEquals(query, request.query());
        }
    }
}