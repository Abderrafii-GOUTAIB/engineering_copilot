package com.abderrafii.engineering_copilot.document.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ConfigurationIngestionIT {

    @Autowired
    private DocumentIngestionService ingestionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldIndexApprovedConfigurationEntries() {

        String source = "config-test/" + UUID.randomUUID()
                + "/application.properties";

        // Sanitized example from an external project.
        String content = """
                payment.retry-limit=3
                payment.timeout=5000
                internal.example=do-not-index
                """;

        try {

            // Configuration ingestion without approval must fail.
            assertThrows(
                    IllegalArgumentException.class,
                    () -> ingestionService.ingest(source, content)
            );

            // Ingest only explicitly approved, safe entries.
            var response = ingestionService.ingest(
                    source,
                    content,
                    Set.of(
                            "payment.retry-limit",
                            "payment.timeout"
                    )
            );

            System.out.println(response);

            var rows = jdbcTemplate.queryForList("""
                    SELECT content,
                           metadata->>'config_key' AS config_key,
                           embedding IS NOT NULL AS embedded
                    FROM vector_store
                    WHERE metadata->>'source' = ?
                    ORDER BY config_key
                    """, source);

            assertEquals(2, rows.size());

            for (var row : rows) {

                assertEquals(true, row.get("embedded"));

                assertFalse(
                        row.get("content").toString()
                                .contains("do-not-index")
                );

                System.out.println(row);
            }

        } finally {

            jdbcTemplate.update("""
                    DELETE FROM vector_store
                    WHERE metadata->>'source' = ?
                    """, source);
        }
    }
}