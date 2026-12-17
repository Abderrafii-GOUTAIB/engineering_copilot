package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentSearchService {

    private final VectorStore vectorStore;

    public DocumentSearchService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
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
}