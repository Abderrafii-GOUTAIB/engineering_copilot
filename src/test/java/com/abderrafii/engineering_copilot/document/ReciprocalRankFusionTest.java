package com.abderrafii.engineering_copilot.document;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import com.abderrafii.engineering_copilot.document.service.ReciprocalRankFusionService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReciprocalRankFusionTest {

    private final ReciprocalRankFusionService rrf =
            new ReciprocalRankFusionService();

    @Test
    void shouldFuseThreeRankedLists() {

        var results = rrf.fuse(
                List.of(
                        List.of(chunk("A"), chunk("B")),
                        List.of(chunk("A"), chunk("C")),
                        List.of(chunk("A"), chunk("D"))
                ),
                2
        );

        // A appears first in all three rankings.
        assertEquals("A", results.get(0).id());

        // Validate final context budget.
        assertEquals(2, results.size());

        // Verify deduplication.
        assertEquals(
                2L,
                results.stream()
                        .map(DocumentSearchResponse::id)
                        .distinct()
                        .count()
        );
    }

    private DocumentSearchResponse chunk(String id) {

        return new DocumentSearchResponse(
                id,
                "Content " + id,
                0.9,
                Map.of()
        );
    }
}