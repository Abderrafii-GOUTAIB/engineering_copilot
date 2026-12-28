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

    // Preserve compatibility with existing callers.
    public List<DocumentSearchResponse> search(
            String query,
            int topK
    ) {
        return search(query, topK, null);
    }

    public List<DocumentSearchResponse> search(
            String query,
            int topK,
            String source
    ) {

        // Ignore empty queries.
        if (query == null || query.isBlank()) {
            return List.of();
        }

        // Validate retrieval size.
        if (topK <= 0) {
            throw new IllegalArgumentException(
                    "Top-K must be positive"
            );
        }

        // Treat blank sources as absent filters.
        String normalizedSource =
                source == null || source.isBlank()
                        ? null
                        : source;

        // Execute lexical retrieval.
        return repository.search(
                query,
                topK,
                normalizedSource
        );
    }
}