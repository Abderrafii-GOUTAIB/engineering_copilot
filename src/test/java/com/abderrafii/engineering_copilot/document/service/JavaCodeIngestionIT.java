package com.abderrafii.engineering_copilot.document.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JavaCodeIngestionIT {

    @Autowired
    private DocumentIngestionService ingestionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldIngestJavaMethodsIntoVectorStore() {

        // Unique source to isolate this test from our existing dataset.
        String source = "ast-test/" + UUID.randomUUID()
                + "/Calculator.java";

        // Example source code from an external project.
        String content = """
                package com.example.math;

                public class Calculator {

                    public int add(int a, int b) {
                        return a + b;
                    }

                    public int subtract(int a, int b) {
                        return a - b;
                    }
                }
                """;

        try {

            // Run our real ingestion pipeline.
            var response = ingestionService.ingest(source, content);
            System.out.println("Ingestion response: " + response);

            // Inspect the actual stored chunks in PostgreSQL.
            var rows = jdbcTemplate.queryForList("""
                    SELECT
                        content,
                        metadata->>'class_name' AS class_name,
                        metadata->>'method_name' AS method_name,
                        metadata->>'chunk_index' AS chunk_index,
                        embedding IS NOT NULL AS embedded
                    FROM vector_store
                    WHERE metadata->>'source' = ?
                    AND metadata->>'symbol_kind' = 'METHOD'
                    ORDER BY (metadata->>'chunk_index')::int
                    """, source);

            System.out.println("Stored chunks: " + rows);
            assertEquals(2, rows.size());

            assertEquals(
                    "add",
                    rows.get(0).get("method_name")
            );

            assertEquals(
                    "subtract",
                    rows.get(1).get("method_name")
            );

            for (var row : rows) {

                assertEquals(
                        "Calculator",
                        row.get("class_name")
                );

                assertEquals(true, row.get("embedded"));

                System.out.println(row);
            }

        } finally {

            // Remove only this test's generated chunks.
            // Keep our existing benchmark dataset unchanged.
            jdbcTemplate.update("""
                    DELETE FROM vector_store
                    WHERE metadata->>'source' = ?
                    """, source);
        }
    }
}