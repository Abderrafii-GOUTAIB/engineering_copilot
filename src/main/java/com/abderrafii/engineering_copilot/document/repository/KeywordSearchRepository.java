package com.abderrafii.engineering_copilot.document.repository;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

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

    public List<DocumentSearchResponse> search(
            String query,
            int topK
    ) {
        // Convert the user query into normalized search terms.
        // Match chunks containing all the required terms.
        // Rank matching chunks by lexical relevance.
        String sqlAnd = """
                WITH search_query AS (
                    SELECT plainto_tsquery(
                        'english', :query
                    ) AS terms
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
                ORDER BY score DESC, v.id
                LIMIT :topK
                """;

        // Convert the user query into normalized lexical terms.
// Combine terms using OR instead of AND.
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
        ORDER BY score DESC, v.id
        LIMIT :topK
        """;



        var params = Map.of(
                "query", query,
                "topK", topK
        );

        // Reuse the existing DocumentSearchResponse DTO.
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