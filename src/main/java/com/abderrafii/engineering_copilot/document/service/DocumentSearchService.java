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
    private final ReciprocalRankFusionService reciprocalRankFusionService;

    // NEW: Pre-retrieval transformation.
    private final QueryTransformationService queryTransformationService;

    @Value("${copilot.retrieval.neighbor-radius:0}")
    private int neighborRadius;

    @Value("${copilot.retrieval.strategy:SEMANTIC}")
    private String retrievalStrategy;

    // NEW: Enable or disable query transformation.
    @Value("${copilot.retrieval.query-transformation-enabled:false}")
    private boolean queryTransformationEnabled;

    public DocumentSearchService(
            VectorStore vectorStore,
            NeighborRetrievalService neighborRetrievalService,
            KeywordSearchService keywordSearchService,
            ReciprocalRankFusionService reciprocalRankFusionService,
            QueryTransformationService queryTransformationService
    ) {
        this.vectorStore = vectorStore;
        this.neighborRetrievalService = neighborRetrievalService;
        this.keywordSearchService = keywordSearchService;
        this.reciprocalRankFusionService = reciprocalRankFusionService;
        this.queryTransformationService = queryTransformationService;
    }

    public List<DocumentSearchResponse> search(
            DocumentSearchRequest request
    ) {

        // STEP 1: Pre-Retrieval.
        // Prepare the request before selecting a search engine.
        var preparedRequest = queryTransformationEnabled
                ? queryTransformationService.transform(request)
                : request;

        // STEP 2: Candidate Retrieval.
        if ("KEYWORD".equalsIgnoreCase(retrievalStrategy)) {
            return keywordSearch(preparedRequest);
        }

        if ("HYBRID".equalsIgnoreCase(retrievalStrategy)) {
            return hybridSearch(preparedRequest);
        }

        var anchors = semanticSearch(preparedRequest);

        // STEP 3: Post-Retrieval.
        // Keep existing semantic neighbor expansion.
        return neighborRetrievalService.expand(
                anchors,
                neighborRadius
        );
    }

    private List<DocumentSearchResponse> semanticSearch(
            DocumentSearchRequest request
    ) {

        var builder = SearchRequest.builder()
                .query(request.query())
                .topK(request.topK())
                .similarityThreshold(
                        request.similarityThreshold()
                );

        // Apply the source filter if available.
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

        var documents = vectorStore.similaritySearch(
                builder.build()
        );

        return documents.stream()
                .map(document -> new DocumentSearchResponse(
                        document.getId(),
                        document.getText(),
                        document.getScore(),
                        document.getMetadata()
                ))
                .toList();
    }

    private List<DocumentSearchResponse> keywordSearch(
            DocumentSearchRequest request
    ) {

        return keywordSearchService.search(
                request.query(),
                request.topK(),
                request.source()
        );
    }

    private List<DocumentSearchResponse> hybridSearch(
            DocumentSearchRequest request
    ) {

        // Both engines receive the same prepared request.
        var semanticResults = semanticSearch(request);

        var keywordResults = keywordSearch(request);

        // Combine rankings using RRF.
        return reciprocalRankFusionService.fuse(
                semanticResults,
                keywordResults,
                request.topK()
        );
    }
}