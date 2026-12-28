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
    private final QueryTransformationService queryTransformationService;

    // NEW: Query rewriting component.
    private final QueryRewritingService queryRewritingService;

    @Value("${copilot.retrieval.neighbor-radius:0}")
    private int neighborRadius;

    @Value("${copilot.retrieval.strategy:SEMANTIC}")
    private String retrievalStrategy;

    @Value("${copilot.retrieval.query-transformation-enabled:false}")
    private boolean queryTransformationEnabled;

    // NEW: Independently control query rewriting.
    @Value("${copilot.retrieval.query-rewriting-enabled:false}")
    private boolean queryRewritingEnabled;

    public DocumentSearchService(
            VectorStore vectorStore,
            NeighborRetrievalService neighborRetrievalService,
            KeywordSearchService keywordSearchService,
            ReciprocalRankFusionService reciprocalRankFusion,
            QueryTransformationService queryTransformationService,
            QueryRewritingService queryRewritingService
    ) {
        this.vectorStore = vectorStore;
        this.neighborRetrievalService = neighborRetrievalService;
        this.keywordSearchService = keywordSearchService;
        this.reciprocalRankFusion = reciprocalRankFusion;
        this.queryTransformationService = queryTransformationService;
        this.queryRewritingService = queryRewritingService;
    }

    public List<DocumentSearchResponse> search(
            DocumentSearchRequest request
    ) {

        // PRE-RETRIEVAL — Step 1: Metadata extraction.
        var preparedRequest = queryTransformationEnabled
                ? queryTransformationService.transform(request)
                : request;

        // PRE-RETRIEVAL — Step 2: Query rewriting.
        if (queryRewritingEnabled) {
            preparedRequest =
                    queryRewritingService.rewrite(preparedRequest);
        }

        // CANDIDATE RETRIEVAL — Select search strategy.
        if ("KEYWORD".equalsIgnoreCase(retrievalStrategy)) {
            return keywordSearch(preparedRequest);
        }

        if ("HYBRID".equalsIgnoreCase(retrievalStrategy)) {
            return hybridSearch(preparedRequest);
        }

        var anchors = semanticSearch(preparedRequest);

        // POST-RETRIEVAL — Existing semantic neighbor expansion.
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
                .similarityThreshold(request.similarityThreshold());

        // Apply optional source filtering.
        if (request.source() != null
                && !request.source().isBlank()) {

            var filter = new FilterExpressionBuilder();

            builder.filterExpression(
                    filter.eq("source", request.source()).build()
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

        var semanticResults = semanticSearch(request);

        var keywordResults = keywordSearch(request);

        return reciprocalRankFusion.fuse(
                semanticResults,
                keywordResults,
                request.topK()
        );
    }
}