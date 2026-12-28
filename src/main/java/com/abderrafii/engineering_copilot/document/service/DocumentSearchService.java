package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentSearchService {

    private final VectorStore vectorStore;
    private final NeighborRetrievalService neighborRetrievalService;
    private final KeywordSearchService keywordSearchService;
    private final ReciprocalRankFusionService reciprocalRankFusion;

    @Value("${copilot.retrieval.neighbor-radius:0}")
    private int neighborRadius;

    @Value("${copilot.retrieval.strategy:SEMANTIC}")
    private String retrievalStrategy;

    public DocumentSearchService(
            VectorStore vectorStore,
            NeighborRetrievalService neighborRetrievalService,
            KeywordSearchService keywordSearchService,
            ReciprocalRankFusionService reciprocalRankFusion
    ) {
        this.vectorStore = vectorStore;
        this.neighborRetrievalService = neighborRetrievalService;
        this.keywordSearchService = keywordSearchService;
        this.reciprocalRankFusion = reciprocalRankFusion;
    }

    public List<DocumentSearchResponse> search(
            DocumentSearchRequest request
    ) {

        // Select the configured retrieval strategy.
        if ("KEYWORD".equalsIgnoreCase(retrievalStrategy)) {
            return keywordSearch(request);
        }

        if ("HYBRID".equalsIgnoreCase(retrievalStrategy)) {
            return hybridSearch(request);
        }

        // Preserve the existing semantic retrieval behavior.
        var anchors = semanticSearch(request);

        return neighborRetrievalService.expand(
                anchors,
                neighborRadius
        );
    }

    /**
     * Retrieve chunks using vector similarity.
     */
    private List<DocumentSearchResponse> semanticSearch(
            DocumentSearchRequest request
    ) {

        // Build the semantic search request.
        var builder = SearchRequest.builder()
                .query(request.query())
                .topK(request.topK())
                .similarityThreshold(
                        request.similarityThreshold()
                );

        // Apply optional metadata filtering.
        if (request.source() != null
                && !request.source().isBlank()) {

            var filter = new FilterExpressionBuilder();

            builder.filterExpression(
                    filter.eq(
                            "source",
                            request.source()
                    ).build()
            );
        }

        // Execute vector similarity search.
        var documents = vectorStore.similaritySearch(
                builder.build()
        );

        // Preserve the ranking returned by the vector store.
        return documents.stream()
                .map(document -> new DocumentSearchResponse(
                        document.getId(),
                        document.getText(),
                        document.getScore(),
                        document.getMetadata()
                ))
                .toList();
    }

    /**
     * Retrieve chunks using PostgreSQL Full-Text Search.
     */
    private List<DocumentSearchResponse> keywordSearch(
            DocumentSearchRequest request
    ) {

        return keywordSearchService.search(
                request.query(),
                request.topK(),
                request.source()
        );
    }

    /**
     * Combine semantic and keyword retrieval using RRF.
     */
    private List<DocumentSearchResponse> hybridSearch(
            DocumentSearchRequest request
    ) {

        // Step 1: Retrieve semantic candidates.
        var semanticResults = semanticSearch(request);

        // Step 2: Retrieve lexical candidates.
        var keywordResults = keywordSearch(request);

        // Step 3: Fuse rankings and remove duplicates.
        // Step 4: Return only the final Top-K chunks.
        return reciprocalRankFusion.fuse(
                semanticResults,
                keywordResults,
                request.topK()
        );
    }
}