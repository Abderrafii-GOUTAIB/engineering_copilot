package com.abderrafii.engineering_copilot.ai.rag.evaluation;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.service.DocumentSearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RetrievalEvaluationIT {

    @Autowired
    private DocumentSearchService searchService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void inspectRetrievalEvidence() throws Exception {

        var resource = new ClassPathResource(
                "evaluation/retrieval-dev.json"
        );

        RetrievalEvaluationCase[] dataset;

        try (var input = resource.getInputStream()) {
            dataset = objectMapper.readValue(
                    input,
                    RetrievalEvaluationCase[].class
            );
        }

        assertTrue(dataset.length > 0);

        var testCase = dataset[0];

        var request = new DocumentSearchRequest(
                testCase.query(),
                5,
                0.53,
                null
        );

        var results = searchService.search(request);

        System.out.println("===== QUERY =====");
        System.out.println(testCase.query());

        System.out.println("\n===== EXPECTED EVIDENCE =====");

        for (var group : testCase.requiredEvidence()) {
            for (var evidence : group.alternatives()) {

                System.out.println("Source: " + evidence.source());
                System.out.println("Text: " + evidence.text());
            }
        }

        System.out.println("\n===== RETRIEVED CHUNKS =====");

        for (var result : results) {

            System.out.println("Source: "
                    + result.metadata().get("source"));

            System.out.println("Chunk: "
                    + result.metadata().get("chunk_index"));

            System.out.println("Score: " + result.score());

            System.out.println("Content: " + result.content());

            System.out.println("-------------------------");
        }
    }
}