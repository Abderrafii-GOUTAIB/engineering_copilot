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
    private final QueryTransformationService queryTransformationService;
    private final QueryRewritingService queryRewritingService;

    // NEW: Multi-query generation.
    private final MultiQueryService multiQueryService;

    @Value("${copilot.retrieval.neighbor-radius:0}")
    private int neighborRadius;

    @Value("${copilot.retrieval.strategy:SEMANTIC}")
    private String retrievalStrategy;

    @Value("${copilot.retrieval.query-transformation-enabled:false}")
    private boolean queryTransformationEnabled;

    @Value("${copilot.retrieval.query-rewriting-enabled:false}")
    private boolean queryRewritingEnabled;

    @Value("${copilot.retrieval.multi-query-enabled:false}")
    private boolean multiQueryEnabled;

    public DocumentSearchService(
            VectorStore vectorStore,
            NeighborRetrievalService neighborRetrievalService,
            KeywordSearchService keywordSearchService,
            ReciprocalRankFusionService reciprocalRankFusionService,
            QueryTransformationService queryTransformationService,
            QueryRewritingService queryRewritingService,
            MultiQueryService multiQueryService
    ) {

        this.vectorStore = vectorStore;
        this.neighborRetrievalService = neighborRetrievalService;
        this.keywordSearchService = keywordSearchService;
        this.reciprocalRankFusionService = reciprocalRankFusionService;
        this.queryTransformationService = queryTransformationService;
        this.queryRewritingService = queryRewritingService;
        this.multiQueryService = multiQueryService;
    }

    public List<DocumentSearchResponse> search(
            DocumentSearchRequest request
    ) {

        // PRE-RETRIEVAL: Metadata extraction.
        var preparedRequest = queryTransformationEnabled
                ? queryTransformationService.transform(request)
                : request;

        List<DocumentSearchResponse> anchors;

        if (multiQueryEnabled) {

            // Multi-query generates alternatives directly.
            // Avoid a separate query rewriting LLM call.
            anchors = multiQuerySearch(preparedRequest);

        } else {

            // Existing single-query rewriting.
            if (queryRewritingEnabled) {
                preparedRequest =
                        queryRewritingService.rewrite(preparedRequest);
            }

            anchors = retrieveCandidates(preparedRequest);
        }

        // Preserve existing behavior for keyword and hybrid search.
        if ("KEYWORD".equalsIgnoreCase(retrievalStrategy)
                || "HYBRID".equalsIgnoreCase(retrievalStrategy)) {
            return anchors;
        }

        // Preserve semantic neighbor expansion.
        return neighborRetrievalService.expand(
                anchors,
                neighborRadius
        );
    }

    private List<DocumentSearchResponse> multiQuerySearch(
            DocumentSearchRequest request
    ) {

        // STEP 1: Generate original + alternative queries.
        var requests = multiQueryService.generate(request);

        // STEP 2: Retrieve candidates for every query.
        List<List<DocumentSearchResponse>> rankedLists =
                requests.stream()
                        .map(this::retrieveCandidates)
                        .toList();

        // If no alternative was generated, preserve original ranking.
        if (rankedLists.size() == 1) {
            return rankedLists.get(0);
        }

        // STEP 3: Merge rankings and keep final Top K.
        return reciprocalRankFusionService.fuse(
                rankedLists,
                request.topK()
        );
    }

    private List<DocumentSearchResponse> retrieveCandidates(
            DocumentSearchRequest request
    ) {

        if ("KEYWORD".equalsIgnoreCase(retrievalStrategy)) {
            return keywordSearch(request);
        }

        if ("HYBRID".equalsIgnoreCase(retrievalStrategy)) {
            return hybridSearch(request);
        }

        return semanticSearch(request);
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

        var semanticResults = semanticSearch(request);

        var keywordResults = keywordSearch(request);

        // First fusion: merge semantic and keyword rankings.
        return reciprocalRankFusionService.fuse(
                semanticResults,
                keywordResults,
                request.topK()
        );
    }
}