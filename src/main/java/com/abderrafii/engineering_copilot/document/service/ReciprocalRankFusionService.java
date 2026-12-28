package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ReciprocalRankFusionService {

    // RRF smoothing constant, independent of TopK.
    private static final int RRF_K = 60;

    public List<DocumentSearchResponse> fuse(
            List<DocumentSearchResponse> semanticResults,
            List<DocumentSearchResponse> keywordResults,
            int topK
    ) {

        // Store each chunk once using its unique ID.
        Map<String, DocumentSearchResponse> documents = new HashMap<>();

        // Accumulate RRF scores from both search engines.
        Map<String, Double> scores = new HashMap<>();

        // Calculate contributions from semantic ranking.
        accumulateScores(semanticResults, documents, scores);

        // Calculate contributions from keyword ranking.
        accumulateScores(keywordResults, documents, scores);

        return scores.entrySet()
                .stream()

                // Sort by descending RRF score.
                // Use chunk ID to resolve ties deterministically.
                .sorted(
                        Map.Entry.<String, Double>comparingByValue(
                                Comparator.reverseOrder()
                        ).thenComparing(Map.Entry.comparingByKey())
                )

                // Keep only the best K chunks.
                .limit(topK)

                // Replace the original score with the RRF score.
                .map(entry -> {
                    DocumentSearchResponse document =
                            documents.get(entry.getKey());

                    return new DocumentSearchResponse(
                            document.id(),
                            document.content(),
                            entry.getValue(),
                            document.metadata()
                    );
                })
                .toList();
    }

    private void accumulateScores(
            List<DocumentSearchResponse> results,
            Map<String, DocumentSearchResponse> documents,
            Map<String, Double> scores
    ) {

        // Each engine should contribute once per chunk.
        var seen = new java.util.HashSet<String>();

        for (int i = 0; i < results.size(); i++) {

            DocumentSearchResponse document = results.get(i);

            if (!seen.add(document.id())) {
                continue;
            }

            // Ranking starts at 1, Java indexes start at 0.
            int rank = i + 1;

            // Apply the RRF formula.
            double rrfScore = 1.0 / (RRF_K + rank);

            // Avoid storing duplicate chunks.
            documents.putIfAbsent(document.id(), document);

            // Add contributions when both engines
            // retrieve the same chunk.
            scores.merge(document.id(), rrfScore, Double::sum);
        }
    }
}