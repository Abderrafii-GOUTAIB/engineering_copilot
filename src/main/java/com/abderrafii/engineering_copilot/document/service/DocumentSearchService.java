package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import com.abderrafii.engineering_copilot.document.model.RetrievalPlan;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.abderrafii.engineering_copilot.document.model.RetrievalPlan.QueryMode.*;

@Service
public class DocumentSearchService {

    private final VectorStore vectorStore;
    private final NeighborRetrievalService neighborRetrievalService;
    private final KeywordSearchService keywordSearchService;
    private final ReciprocalRankFusionService reciprocalRankFusionService;
    private final QueryTransformationService queryTransformationService;
    private final QueryRewritingService queryRewritingService;
    private final MultiQueryService multiQueryService;

    // NEW: LLM-based strategy selection.
    private final LlmAdaptiveRetrievalService adaptiveRetrievalService;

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

    @Value("${copilot.retrieval.adaptive-enabled:false}")
    private boolean adaptiveEnabled;

    public DocumentSearchService(
            VectorStore vectorStore,
            NeighborRetrievalService neighborRetrievalService,
            KeywordSearchService keywordSearchService,
            ReciprocalRankFusionService reciprocalRankFusionService,
            QueryTransformationService queryTransformationService,
            QueryRewritingService queryRewritingService,
            MultiQueryService multiQueryService,
            LlmAdaptiveRetrievalService adaptiveRetrievalService
    ) {
        this.vectorStore = vectorStore;
        this.neighborRetrievalService = neighborRetrievalService;
        this.keywordSearchService = keywordSearchService;
        this.reciprocalRankFusionService = reciprocalRankFusionService;
        this.queryTransformationService = queryTransformationService;
        this.queryRewritingService = queryRewritingService;
        this.multiQueryService = multiQueryService;
        this.adaptiveRetrievalService = adaptiveRetrievalService;
    }

    public List<DocumentSearchResponse> search(
            DocumentSearchRequest request
    ) {

        // 1. Metadata extraction.
        var preparedRequest = queryTransformationEnabled
                ? queryTransformationService.transform(request)
                : request;

        // 2. Select the retrieval plan per query.
        long startedAt = System.nanoTime();

        RetrievalPlan plan = adaptiveEnabled
                ? adaptiveRetrievalService.select(preparedRequest)
                : staticPlan();

        long routingMs =
                (System.nanoTime() - startedAt) / 1_000_000;

        System.out.printf(
                "Retrieval plan: %s | Routing: %d ms%n",
                plan,
                routingMs
        );

        List<DocumentSearchResponse> candidates;

        // 3. Execute the selected plan.
        if (plan.queryMode() == MULTI_QUERY) {

            candidates = multiQuerySearch(
                    preparedRequest,
                    plan.strategy()
            );

        } else {

            if (plan.queryMode() == REWRITE) {
                preparedRequest =
                        queryRewritingService.rewrite(preparedRequest);
            }

            candidates = retrieveCandidates(
                    preparedRequest,
                    plan.strategy()
            );
        }

        // 4. Preserve existing semantic neighbor expansion.
        if ("SEMANTIC".equalsIgnoreCase(plan.strategy())) {

            return neighborRetrievalService.expand(
                    candidates,
                    neighborRadius
            );
        }

        return candidates;
    }

    private RetrievalPlan staticPlan() {

        var mode = multiQueryEnabled
                ? MULTI_QUERY
                : queryRewritingEnabled
                ? REWRITE
                : DIRECT;

        return new RetrievalPlan(retrievalStrategy, mode);
    }

    private List<DocumentSearchResponse> multiQuerySearch(
            DocumentSearchRequest request,
            String strategy
    ) {

        var requests = multiQueryService.generate(request);

        List<List<DocumentSearchResponse>> rankedLists =
                requests.stream()
                        .map(query ->
                                retrieveCandidates(query, strategy)
                        )
                        .toList();

        if (rankedLists.size() == 1) {
            return rankedLists.getFirst();
        }

        return reciprocalRankFusionService.fuse(
                rankedLists,
                request.topK()
        );
    }

    private List<DocumentSearchResponse> retrieveCandidates(
            DocumentSearchRequest request,
            String strategy
    ) {

        if ("KEYWORD".equalsIgnoreCase(strategy)) {
            return keywordSearch(request);
        }

        if ("HYBRID".equalsIgnoreCase(strategy)) {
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
                .similarityThreshold(request.similarityThreshold());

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

        return reciprocalRankFusionService.fuse(
                semanticSearch(request),
                keywordSearch(request),
                request.topK()
        );
    }
}