package com.abderrafii.engineering_copilot.document.repository;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

@Repository
public class NeighborChunkRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;

    public NeighborChunkRepository(
            NamedParameterJdbcTemplate jdbcTemplate,
            JsonMapper jsonMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.jsonMapper = jsonMapper;
    }

    public List<DocumentSearchResponse> findNeighbors(
            String documentId,
            int startIndex,
            int endIndex
    ) {

        // Retrieve chunks belonging to the same parent document.
        // No vector similarity search is performed.
        String sql = """
                SELECT id, content, metadata
                FROM vector_store
                WHERE metadata->>'parent_document_id' = :documentId
                AND (metadata->>'chunk_index')::int
                    BETWEEN :startIndex AND :endIndex
                ORDER BY (metadata->>'chunk_index')::int
                """;

        var params = Map.of(
                "documentId", documentId,
                "startIndex", startIndex,
                "endIndex", endIndex
        );

        // Map database rows directly to the existing DTO.
        // Neighbors have no calculated similarity score.
        return jdbcTemplate.query(sql, params, (rs, rowNum) ->
                new DocumentSearchResponse(
                        rs.getString("id"),
                        rs.getString("content"),
                        null,
                        jsonMapper.readValue(
                                rs.getString("metadata"),
                                new TypeReference<Map<String, Object>>() {}
                        )
                )
        );
    }
}