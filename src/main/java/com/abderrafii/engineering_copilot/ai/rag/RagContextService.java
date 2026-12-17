package com.abderrafii.engineering_copilot.ai.rag;

import com.abderrafii.engineering_copilot.ai.rag.model.RagContext;
import com.abderrafii.engineering_copilot.ai.rag.model.SourceReference;
import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.service.DocumentSearchService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RagContextService {

    private final DocumentSearchService searchService;
    private final int topK;
    private final double similarityThreshold;


    public RagContextService(
            DocumentSearchService searchService,
            @Value("${copilot.rag.top-k}") int topK,
            @Value("${copilot.rag.similarity-threshold}")
            double similarityThreshold) {

        this.searchService = searchService;
        this.topK = topK;
        this.similarityThreshold = similarityThreshold;
    }

    public RagContext buildContext(String query) {

        var request = new DocumentSearchRequest(
                query,
                topK,
                similarityThreshold,
                null
        );

        var documents = searchService.search(request);

        if (documents.isEmpty()) {
            return new RagContext("", List.of());
        }

        String content = documents.stream()
                .map(document -> """
                        Source: %s
                        Content:
                        %s
                        """.formatted(
                        document.metadata().get("source"),
                        document.content()
                ))
                .collect(Collectors.joining("\n---\n"));

        List<SourceReference> sources = documents.stream()
                .map(document -> new SourceReference(
                        document.id(),
                        (String) document.metadata().get("source"),
                        document.metadata().get("chunk_index") instanceof Number index
                                ? index.intValue()
                                : null,
                        document.score()
                ))
                .toList();

        return new RagContext(content, sources);
    }
}