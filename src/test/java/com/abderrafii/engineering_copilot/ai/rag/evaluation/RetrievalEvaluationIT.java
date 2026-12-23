package com.abderrafii.engineering_copilot.ai.rag.evaluation;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.service.DocumentSearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.ObjectMapper;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RetrievalEvaluationIT {

    @Autowired
    private DocumentSearchService searchService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void inspectRetrievalEvidence() throws Exception {

        var resource = new ClassPathResource(
                "evaluation/retrieval-dev.json"
        );

        RetrievalEvaluationCase[] dataset;

        try (var input = resource.getInputStream()) {
            dataset = objectMapper.readValue(
                    input,
                    RetrievalEvaluationCase[].class
            );
        }

        assertTrue(dataset.length > 0);

        var testCase = dataset[0];

        var request = new DocumentSearchRequest(
                testCase.query(),
                13,
                0.0,
                "zero-shot-reading-comprehension-by-cross-lingual-transfer-learning-with-multi-lingual-language-representation-model.md"
        );

        var results = searchService.search(request);

        System.out.println("===== QUERY =====");
        System.out.println(testCase.query());

        System.out.println("\n===== EXPECTED EVIDENCE =====");

        for (var group : testCase.requiredEvidence()) {
            for (var evidence : group.alternatives()) {

                System.out.println("Source: " + evidence.source());
                System.out.println("Text: " + evidence.text());
            }
        }

        System.out.println("\n===== RETRIEVED CHUNKS =====");

        int rank = 1;

        for (var result : results) {
            System.out.printf(
                    "Rank: %d | Chunk: %s | Score: %.4f | Source: %s%n",
                    rank++,
                    result.metadata().get("chunk_index"),
                    result.score(),
                    result.metadata().get("section"),
                    result.metadata().get("source")
            );
        }

        System.out.println("Total retrieved: " + results.size());
    }


    @Test
    void evaluateBaseline() throws Exception {

        var resource = new ClassPathResource(
                "evaluation/retrieval-dev.json"
        );

        RetrievalEvaluationCase[] dataset;

        try (var input = resource.getInputStream()) {
            dataset = objectMapper.readValue(
                    input,
                    RetrievalEvaluationCase[].class
            );
        }

        assertTrue(dataset.length > 0);

        int totalExpected = 0;
        int totalCovered = 0;
        int fullyCoveredQueries = 0;

        for (var testCase : dataset) {

            var request = new DocumentSearchRequest(
                    testCase.query(),
                    5,
                    0.53,
                    null
            );


            var results = searchService.search(request);

            var chunks = results.stream()
                    .map(result -> new RetrievedChunk(
                            String.valueOf(result.metadata().get("source")),
                            String.valueOf(result.metadata().get("parent_document_id")),
                            ((Number) result.metadata()
                                    .get("chunk_index")).intValue(),
                            result.content()
                    ))
                    .toList();

            int expected = testCase.requiredEvidence().size();
            int covered = 0;

            for (var group : testCase.requiredEvidence()) {

                boolean found = group.alternatives().stream()
                        .anyMatch(evidence ->
                                containsEvidence(chunks, evidence));

                if (found) {
                    covered++;
                }
            }

            totalExpected += expected;
            totalCovered += covered;

            if (covered == expected && expected > 0) {
                fullyCoveredQueries++;
            }

            System.out.printf(
                    "Case: %s | Evidence: %d/%d | Chunks: %d%n",
                    testCase.id(),
                    covered,
                    expected,
                    chunks.size()
            );
        }

        double evidenceRecall = totalExpected == 0
                ? 0.0
                : (double) totalCovered / totalExpected;

        System.out.println("\n===== BASELINE RESULTS =====");

        System.out.printf("Questions: %d%n", dataset.length);
        System.out.printf("Expected evidence: %d%n", totalExpected);
        System.out.printf("Covered evidence: %d%n", totalCovered);
        System.out.printf("Evidence Recall: %.2f%%%n",
                evidenceRecall * 100);

        System.out.printf("Fully covered queries: %d/%d%n",
                fullyCoveredQueries, dataset.length);
    }

    private record RetrievedChunk(
            String source,
            String parentId,
            int index,
            String content
    ) {
    }

    private boolean containsEvidence(
            List<RetrievedChunk> chunks,
            RetrievalEvaluationCase.Evidence evidence
    ) {
        var sortedChunks = chunks.stream()
                .filter(chunk ->
                        chunk.source().equals(evidence.source()))
                .sorted(Comparator
                        .comparing(RetrievedChunk::parentId)
                        .thenComparingInt(RetrievedChunk::index))
                .toList();

        String expected = normalize(evidence.text());

        if (expected.isEmpty()) {
            return false;
        }

        StringBuilder context = new StringBuilder();

        RetrievedChunk previous = null;

        for (var chunk : sortedChunks) {

            if (previous == null
                    || !previous.parentId().equals(chunk.parentId())
                    || chunk.index() != previous.index() + 1) {

                context.setLength(0);
            }

            appendWithoutOverlap(
                    context,
                    normalize(chunk.content())
            );

            if (context.toString().contains(expected)) {
                return true;
            }

            previous = chunk;
        }

        return false;
    }

    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private void appendWithoutOverlap(
            StringBuilder context,
            String nextChunk
    ) {
        if (context.isEmpty()) {
            context.append(nextChunk);
            return;
        }

        String existing = context.toString();

        int maxOverlap = Math.min(
                existing.length(),
                nextChunk.length()
        );

        for (int length = maxOverlap; length >= 20; length--) {
            if (existing.endsWith(nextChunk.substring(0, length))) {
                context.append(nextChunk.substring(length));
                return;
            }
        }

        context.append(" ").append(nextChunk);
    }
}