package com.abderrafii.engineering_copilot.document;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.service.QueryTransformationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        properties = "copilot.retrieval.query-transformation-mode=LLM"
)
class LlmQueryTransformationIT {

    @Autowired
    private QueryTransformationService service;

    @Test
    void shouldExtractDocumentFromNaturalQuestion() {

        var request = new DocumentSearchRequest(
                "According to data-persistence.md, are ACID principles respected?",
                5,
                0.53,
                null
        );

        var transformed = service.transform(request);

        System.out.println("Original: " + request);
        System.out.println("Transformed: " + transformed);

        assertEquals(
                "data-persistence.md",
                transformed.source()
        );
    }

    @Test
    void shouldNotInventDocumentForNaturalQuestion() {

        var request = new DocumentSearchRequest(
                "Are the ACID principles respected?",
                5,
                0.53,
                null
        );

        var transformed = service.transform(request);

        System.out.println("Original: " + request);
        System.out.println("Transformed: " + transformed);

        assertNull(transformed.source());
        assertEquals(request.query(), transformed.query());
    }
}