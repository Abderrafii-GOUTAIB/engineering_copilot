package com.abderrafii.engineering_copilot.document;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.model.QueryMetadata;
import com.abderrafii.engineering_copilot.document.repository.SourceRepository;
import com.abderrafii.engineering_copilot.document.service.LlmQueryMetadataExtractor;
import com.abderrafii.engineering_copilot.document.service.QueryTransformationService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QueryTransformationServiceTest {

    private final SourceRepository repository =
            mock(SourceRepository.class);

    private final LlmQueryMetadataExtractor llmExtractor =
            mock(LlmQueryMetadataExtractor.class);

    @Test
    void shouldSupportDeterministicExtraction() {

        var service = new QueryTransformationService(
                repository, llmExtractor, "DETERMINISTIC"
        );

        when(repository.existsBySource("payment.md"))
                .thenReturn(true);

        var request = request(
                "In the paper \"Payment\", What is the retry limit?"
        );

        var result = service.transform(request);

        assertEquals("What is the retry limit?", result.query());
        assertEquals("payment.md", result.source());
        verifyNoInteractions(llmExtractor);
    }

    @Test
    void shouldSupportLlmExtraction() {

        var service = new QueryTransformationService(
                repository, llmExtractor, "LLM"
        );

        String query =
                "According to data-persistence.md, are ACID principles respected?";

        when(llmExtractor.extract(query))
                .thenReturn(new QueryMetadata(
                        "data-persistence.md",
                        "are ACID principles respected?"
                ));

        when(repository.existsBySource("data-persistence.md"))
                .thenReturn(true);

        var result = service.transform(request(query));

        assertEquals("data-persistence.md", result.source());
        assertEquals("are ACID principles respected?", result.query());
    }

    @Test
    void shouldRejectInventedDocument() {

        var service = new QueryTransformationService(
                repository, llmExtractor, "LLM"
        );

        String query = "Are ACID principles respected?";

        when(llmExtractor.extract(query))
                .thenReturn(new QueryMetadata(
                        "data-persistence.md",
                        query
                ));

        var original = request(query);

        assertSame(original, service.transform(original));
        verifyNoInteractions(repository);
    }

    @Test
    void shouldFallbackWhenSourceDoesNotExist() {

        var service = new QueryTransformationService(
                repository, llmExtractor, "LLM"
        );

        String query = "According to unknown.md, what is ACID?";

        when(llmExtractor.extract(query))
                .thenReturn(new QueryMetadata(
                        "unknown.md",
                        "what is ACID?"
                ));

        when(repository.existsBySource("unknown.md"))
                .thenReturn(false);

        var original = request(query);

        assertSame(original, service.transform(original));
    }

    @Test
    void shouldFallbackWhenLlmFails() {

        var service = new QueryTransformationService(
                repository, llmExtractor, "LLM"
        );

        String query = "Are ACID principles respected?";

        when(llmExtractor.extract(query))
                .thenThrow(new RuntimeException("LLM unavailable"));

        var original = request(query);

        assertSame(original, service.transform(original));
    }

    @Test
    void shouldPreserveExplicitSource() {

        var service = new QueryTransformationService(
                repository, llmExtractor, "LLM"
        );

        var original = new DocumentSearchRequest(
                "Are ACID principles respected?",
                5,
                0.53,
                "data-persistence.md"
        );

        assertSame(original, service.transform(original));
        verifyNoInteractions(llmExtractor, repository);
    }

    private DocumentSearchRequest request(String query) {
        return new DocumentSearchRequest(
                query, 5, 0.53, null
        );
    }
}