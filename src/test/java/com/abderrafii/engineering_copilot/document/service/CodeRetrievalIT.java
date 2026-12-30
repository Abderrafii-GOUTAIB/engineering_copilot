package com.abderrafii.engineering_copilot.document.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CodeRetrievalIT {

    @Autowired
    private DocumentIngestionService ingestionService;

    @Autowired
    private KeywordSearchService keywordSearchService;

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void compareCodeRetrievalStrategies() {

        // Isolate our test data from the existing knowledge base.
        String source = "code-test/" + UUID.randomUUID()
                + "/Calculator.java";

        String content = """
                package com.example.math;

                public class Calculator {

                    public int add(int a, int b) {
                        return a + b;
                    }

                    public int subtract(int a, int b) {
                        return a - b;
                    }

                    public int multiply(int a, int b) {
                        return a * b;
                    }
                }
                """;

        try {

            // 1. Ingest all three methods.
            ingestionService.ingest(source, content);

            // 2. Exact symbol lookup using AST metadata.
            var exactResults = jdbcTemplate.queryForList("""
                    SELECT content,
                           metadata->>'method_name' AS method_name
                    FROM vector_store
                    WHERE metadata->>'source' = ?
                      AND metadata->>'method_name' = ?
                    """, source, "subtract");

            assertEquals(1, exactResults.size());

            System.out.println("\n===== SYMBOL LOOKUP =====");
            exactResults.forEach(System.out::println);

            // 3. Keyword search using the existing service.
            var keywordResults = keywordSearchService.search(
                    "subtract",
                    2,
                    source
            );

            System.out.println("\n===== KEYWORD SEARCH =====");

            keywordResults.forEach(result ->
                    System.out.println(
                            result.metadata().get("method_name")
                    )
            );

            // 4. Semantic search without using the exact method name.
            var semanticResults = vectorStore.similaritySearch(
                    SearchRequest.builder()
                            .query("""
                                    How do we calculate the difference
                                    between two numbers?
                                    """)
                            .topK(2)
                            .similarityThreshold(0.0)
                            .filterExpression(
                                    new FilterExpressionBuilder()
                                            .eq("source", source)
                                            .build()
                            )
                            .build()
            );

            System.out.println("\n===== SEMANTIC SEARCH =====");

            int rank = 1;

            for (var result : semanticResults) {

                System.out.printf(
                        "Rank: %d | Method: %s%n",
                        rank++,
                        result.getMetadata().get("method_name")
                );
            }

        } finally {

            // Clean up only the generated test data.
            jdbcTemplate.update("""
                    DELETE FROM vector_store
                    WHERE metadata->>'source' = ?
                    """, source);
        }
    }
}