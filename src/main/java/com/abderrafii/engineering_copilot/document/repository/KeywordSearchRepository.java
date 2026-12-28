package com.abderrafii.engineering_copilot.document.repository;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Types;
import java.util.List;
import java.util.Map;

@Repository
public class KeywordSearchRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;

    public KeywordSearchRepository(
            NamedParameterJdbcTemplate jdbcTemplate,
            JsonMapper jsonMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.jsonMapper = jsonMapper;
    }

    // Preserve compatibility with existing callers.
    public List<DocumentSearchResponse> search(
            String query,
            int topK
    ) {
        return search(query, topK, null);
    }

    public List<DocumentSearchResponse> search(
            String query,
            int topK,
            String source
    ) {

        // Normalize query terms using PostgreSQL FTS.
        // Combine terms using OR.
        // Optionally restrict retrieval to a specific source.
        // Rank matching chunks by lexical relevance.

        String sql = """
                WITH search_query AS (
                    SELECT
                        string_agg(
                            quote_literal(term),
                            ' | '
                        )::tsquery AS terms
                    FROM unnest(
                        tsvector_to_array(
                            to_tsvector('english', :query)
                        )
                    ) AS t(term)
                )
                SELECT
                    v.id,
                    v.content,
                    v.metadata,
                    ts_rank(
                        to_tsvector('english', v.content),
                        q.terms
                    ) AS score
                FROM vector_store v
                CROSS JOIN search_query q
                WHERE to_tsvector('english', v.content)
                      @@ q.terms
                  AND (
                      :source IS NULL
                      OR v.metadata ->> 'source' = :source
                  )
                ORDER BY score DESC, v.id
                LIMIT :topK
                """;

        // Explicit SQL type allows nullable source parameters.
        var params = new MapSqlParameterSource()
                .addValue("query", query)
                .addValue("topK", topK)
                .addValue("source", source, Types.VARCHAR);

        // Map SQL results to the existing response DTO.
        return jdbcTemplate.query(sql, params, (rs, rowNum) ->
                new DocumentSearchResponse(
                        rs.getString("id"),
                        rs.getString("content"),
                        rs.getDouble("score"),
                        jsonMapper.readValue(
                                rs.getString("metadata"),
                                new TypeReference<Map<String, Object>>() {}
                        )
                )
        );
    }
}