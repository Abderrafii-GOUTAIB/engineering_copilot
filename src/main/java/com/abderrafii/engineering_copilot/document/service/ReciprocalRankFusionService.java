package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Component
public class ReciprocalRankFusionService {

    private static final int RRF_K = 60;

    // Existing method used by Hybrid Search.
    public List<DocumentSearchResponse> fuse(
            List<DocumentSearchResponse> semanticResults,
            List<DocumentSearchResponse> keywordResults,
            int topK
    ) {

        return fuse(
                List.of(semanticResults, keywordResults),
                topK
        );
    }

    // NEW: Support any number of ranked result lists.
    public List<DocumentSearchResponse> fuse(
            List<List<DocumentSearchResponse>> rankedLists,
            int topK
    ) {

        Map<String, DocumentSearchResponse> documents =
                new HashMap<>();

        Map<String, Double> scores = new HashMap<>();

        // Accumulate RRF contributions from every search.
        for (var results : rankedLists) {
            accumulateScores(results, documents, scores);
        }

        return scores.entrySet()
                .stream()
                .sorted(
                        Map.Entry.<String, Double>comparingByValue(
                                Comparator.reverseOrder()
                        ).thenComparing(Map.Entry.comparingByKey())
                )

                // Keep the final context budget fixed.
                .limit(topK)

                .map(entry -> {

                    var document = documents.get(entry.getKey());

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

        // Each ranking contributes once per chunk.
        var seen = new HashSet<String>();

        for (int i = 0; i < results.size(); i++) {

            var document = results.get(i);

            if (!seen.add(document.id())) {
                continue;
            }

            int rank = i + 1;

            double rrfScore = 1.0 / (RRF_K + rank);

            documents.putIfAbsent(
                    document.id(),
                    document
            );

            scores.merge(
                    document.id(),
                    rrfScore,
                    Double::sum
            );
        }
    }
}