package com.abderrafii.engineering_copilot.ai.embedding;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class EmbeddingIT {

    private double cosineSimilarity(float[] a, float[] b) {

        double dotProduct = 0;
        double normA = 0;
        double normB = 0;

        for (int i = 0; i < a.length; i++) {
            dotProduct += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }

        return dotProduct /
                (Math.sqrt(normA) * Math.sqrt(normB));
    }

    @Autowired
    private EmbeddingModel embeddingModel;

    @Test
    void shouldGenerateEmbedding() {

        float[] embedding = embeddingModel.embed(
                "Add a new payment method"
        );

        System.out.println(
                "Embedding dimensions: " + embedding.length
        );

        assertEquals(768, embedding.length);
    }
    @Test
    void shouldMeasureSemanticSimilarity() {

        float[] a = embeddingModel.embed(
                "Add a new payment method");

        float[] b = embeddingModel.embed(
                "Integrate a new payment option");

        float[] c = embeddingModel.embed(
                "Reset user password");

        double similarityAB = cosineSimilarity(a, b);
        double similarityAC = cosineSimilarity(a, c);

        System.out.println("Similarity A-B: " + similarityAB);
        System.out.println("Similarity A-C: " + similarityAC);

        assertTrue(similarityAB > similarityAC);
    }
}