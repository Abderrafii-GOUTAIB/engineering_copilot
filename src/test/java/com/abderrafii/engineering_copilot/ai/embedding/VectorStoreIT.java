package com.abderrafii.engineering_copilot.ai.embedding;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class VectorStoreIT {

    @Autowired
    private VectorStore vectorStore;

    @Test
    void shouldStoreAndRetrieveRelevantDocuments() {

        List<Document> documents = List.of(
                new Document(
                        "Payment transactions are processed asynchronously using AWS SQS.",
                        Map.of("module", "payment")
                ),
                new Document(
                        "Payment operations must implement idempotency.",
                        Map.of("module", "payment")
                ),
                new Document(
                        "Users can reset their password via email.",
                        Map.of("module", "authentication")
                )
        );

        try {
            vectorStore.add(documents);

            List<Document> results = vectorStore.similaritySearch(
                    SearchRequest.builder()
                            .query("Integrate a new payment method")
                            .topK(2)
                            .build()
            );

            assertNotNull(results);
            assertEquals(2, results.size());

            results.forEach(document -> {
                System.out.println("Content: " + document.getText());
                System.out.println("Score: " + document.getScore());
                System.out.println("Metadata: " + document.getMetadata());
            });

            assertTrue(results.stream().allMatch(
                    document -> "payment".equals(
                            document.getMetadata().get("module")
                    )
            ));

        } finally {
            vectorStore.delete(
                    documents.stream()
                            .map(Document::getId)
                            .toList()
            );
        }
    }
}