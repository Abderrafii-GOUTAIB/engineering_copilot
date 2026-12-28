package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.repository.SourceRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QueryTransformationServiceTest {

    private final SourceRepository repository =
            mock(SourceRepository.class);

    private final QueryTransformationService service =
            new QueryTransformationService(repository);

    @Test
    void shouldExtractQuestionAndSource() {

        // Simulate an existing document.
        when(repository.existsBySource(
                "sentiment-analysis-of-twitter-data.md"
        )).thenReturn(true);

        var request = new DocumentSearchRequest(
                """
                In the paper "Sentiment Analysis of Twitter Data", What is the embedding dimension?
                """.trim(),
                5,
                0.53,
                null
        );

        var result = service.transform(request);

        // Verify the transformed query and source.
        assertEquals(
                "What is the embedding dimension?",
                result.query()
        );

        assertEquals(
                "sentiment-analysis-of-twitter-data.md",
                result.source()
        );

        // Retrieval settings must remain unchanged.
        assertEquals(request.topK(), result.topK());
        assertEquals(
                request.similarityThreshold(),
                result.similarityThreshold()
        );
    }

    @Test
    void shouldPreserveNaturalQuestionWithoutTitle() {

        var request = new DocumentSearchRequest(
                "Are the ACID principles respected?",
                5,
                0.53,
                null
        );

        var result = service.transform(request);

        // No transformation or database lookup required.
        assertSame(request, result);
        verifyNoInteractions(repository);
    }

    @Test
    void shouldFallbackWhenSourceDoesNotExist() {

        when(repository.existsBySource("unknown-paper.md"))
                .thenReturn(false);

        var request = new DocumentSearchRequest(
                "In the paper \"Unknown Paper\", What is the baseline?",
                5,
                0.53,
                null
        );

        var result = service.transform(request);

        assertSame(request, result);
    }

    @Test
    void shouldPreserveExplicitSource() {

        var request = new DocumentSearchRequest(
                "Are the ACID principles respected?",
                5,
                0.53,
                "data-persistence.md"
        );

        var result = service.transform(request);

        assertSame(request, result);
        verifyNoInteractions(repository);
    }
}