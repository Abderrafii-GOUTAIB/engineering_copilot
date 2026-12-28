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
    @Value("${copilot.retrieval.neighbor-radius:0}")
    private int neighborRadius;
    private final KeywordSearchService keywordSearchService;
    @Value("${copilot.retrieval.strategy}")
    private String retrievalStrategy;

    public DocumentSearchService(VectorStore vectorStore, NeighborRetrievalService neighborRetrievalService, KeywordSearchService keywordSearchService) {
        this.vectorStore = vectorStore;
        this.neighborRetrievalService = neighborRetrievalService;
        this.keywordSearchService = keywordSearchService;
    }

    public List<DocumentSearchResponse> search(
            DocumentSearchRequest request) {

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


        var searchRequest = builder.build();


        if ("KEYWORD".equalsIgnoreCase(retrievalStrategy)) {
            return keywordSearchService.search(
                    searchRequest.getQuery(),
                    searchRequest.getTopK()
            );
        }


        var documents = vectorStore.similaritySearch(
                searchRequest
        );


        var anchorResponses = documents.stream()
                .map(document -> new DocumentSearchResponse(
                        document.getId(),
                        document.getText(),
                        document.getScore(),
                        document.getMetadata()
                ))
                .toList();

        return neighborRetrievalService.expand(
                anchorResponses,
                neighborRadius
        );
    }
}