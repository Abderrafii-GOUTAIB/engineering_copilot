package com.abderrafii.engineering_copilot.document.repository;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;

@Repository
public class SourceRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SourceRepository(
            NamedParameterJdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsBySource(String source) {

        // Verify that the document source actually exists.
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM vector_store
                    WHERE metadata ->> 'source' = :source
                )
                """;

        Boolean exists = jdbcTemplate.queryForObject(
                sql,
                Map.of("source", source),
                Boolean.class
        );

        return Boolean.TRUE.equals(exists);
    }
}