package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import com.abderrafii.engineering_copilot.document.repository.KeywordSearchRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KeywordSearchService {

    private final KeywordSearchRepository repository;

    public KeywordSearchService(
            KeywordSearchRepository repository
    ) {
        this.repository = repository;
    }

    public List<DocumentSearchResponse> search(
            String query,
            int topK
    ) {


        if (query == null || query.isBlank()) {
            return List.of();
        }


        if (topK <= 0) {
            throw new IllegalArgumentException(
                    "Top-K must be positive"
            );
        }


        // Execute keyword retrieval.
        var results = repository.search(query, topK);

        // Temporary diagnostic to distinguish matching
        // failures from evidence coverage failures.
        System.out.println("Query: " + query);
        System.out.println("Retrieved chunks: " + results.size());

        return results;
    }
}