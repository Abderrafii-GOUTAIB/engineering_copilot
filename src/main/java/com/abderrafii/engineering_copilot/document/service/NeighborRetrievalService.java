package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import com.abderrafii.engineering_copilot.document.repository.NeighborChunkRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NeighborRetrievalService {

    private final NeighborChunkRepository repository;

    public NeighborRetrievalService(
            NeighborChunkRepository repository
    ) {
        this.repository = repository;
    }

    public List<DocumentSearchResponse> expand(
            List<DocumentSearchResponse> anchors,
            int radius
    ) {

        // Validate the expansion radius.
        if (radius < 0) {
            throw new IllegalArgumentException(
                    "Neighbor radius must be >= 0"
            );
        }

        // Radius 0 disables Neighbor Retrieval.
        // Used for our baseline benchmark.
        if (radius == 0) {
            return List.copyOf(anchors);
        }

        // Store anchors first to preserve their original
        // similarity scores and insertion order.
        Map<String, DocumentSearchResponse> results =
                new LinkedHashMap<>();

        anchors.forEach(anchor ->
                results.putIfAbsent(anchor.id(), anchor)
        );

        for (var anchor : anchors) {

            // Extract the metadata created during ingestion.
            var metadata = anchor.metadata();

            // Skip expansion if required metadata is missing.
            // The original anchor is still preserved.
            if (metadata == null
                    || !(metadata.get("parent_document_id")
                    instanceof String documentId)
                    || !(metadata.get("chunk_index")
                    instanceof Number index)
                    || !(metadata.get("total_chunks")
                    instanceof Number total)) {
                continue;
            }

            int chunkIndex = index.intValue();
            int totalChunks = total.intValue();

            // Validate the document identity and chunk position.
            if (documentId.isBlank()
                    || chunkIndex < 0
                    || chunkIndex >= totalChunks) {
                continue;
            }

            // Calculate the previous and next chunk positions.
            // Prevent exceeding document boundaries.
            int startIndex = (int) Math.max(
                    0L, (long) chunkIndex - radius
            );

            int endIndex = (int) Math.min(
                    totalChunks - 1L,
                    (long) chunkIndex + radius
            );

            // Retrieve neighbors using deterministic SQL.
            var neighbors = repository.findNeighbors(
                    documentId,
                    startIndex,
                    endIndex
            );

            // Deduplicate chunks without overwriting
            // the original anchors and their scores.
            neighbors.forEach(neighbor ->
                    results.putIfAbsent(
                            neighbor.id(),
                            neighbor
                    )
            );
        }

        // Return the expanded retrieval results.
        return List.copyOf(results.values());
    }
}