package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentIngestionResponse;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.text.BreakIterator;
import java.util.*;

import static org.springframework.ai.vectorstore.SimpleVectorStore.EmbeddingMath.cosineSimilarity;

@Service
public class DocumentIngestionService {

    private final VectorStore vectorStore;

    private final EmbeddingModel embeddingModel;
    private final JavaCodeChunker javaCodeChunker;
    private final PropertiesChunker propertiesChunker;
    private final TokenTextSplitter textSplitter =
            TokenTextSplitter.builder()
                    .withChunkSize(500)
                    .withChunkOverlap(0)
                    .build();

    public DocumentIngestionService(VectorStore vectorStore,
                                    EmbeddingModel embeddingModel,
                                    JavaCodeChunker javaCodeChunker,
                                    PropertiesChunker propertiesChunker) {
        this.vectorStore = vectorStore;
        this.embeddingModel = embeddingModel;
        this.javaCodeChunker = javaCodeChunker;
        this.propertiesChunker = propertiesChunker;
    }

    // Preserve compatibility with existing ingestion calls.
    public DocumentIngestionResponse ingest(
            String filename,
            String content
    ) {
        return ingest(filename, content, Set.of());
    }

    // Overload supporting approved configuration keys.
    public DocumentIngestionResponse ingest(
            String filename,
            String content,
            Set<String> approvedConfigKeys
    ) {

        Document document = new Document(
                content,
                Map.of("source", filename)
        );

        String normalizedFilename =
                filename.toLowerCase(Locale.ROOT);

        List<Document> chunks;

        // Select the appropriate chunking strategy.
        if (normalizedFilename.endsWith(".java")) {

            chunks = javaCodeChunker.split(document);

        } else if (normalizedFilename.endsWith(".properties")) {

            chunks = propertiesChunker.split(
                    document,
                    approvedConfigKeys
            );

        } else {

            chunks = splitSemantically(document);
        }

        List<Document> enrichedChunks = new ArrayList<>();

        for (int i = 0; i < chunks.size(); i++) {

            Document chunk = chunks.get(i);

            Map<String, Object> metadata =
                    new HashMap<>(chunk.getMetadata());

            metadata.put("source", filename);
            metadata.put("chunk_index", i);
            metadata.put("total_chunks", chunks.size());
            metadata.put("parent_document_id", document.getId());

            enrichedChunks.add(
                    new Document(chunk.getText(), metadata)
            );
        }

        vectorStore.add(enrichedChunks);

        return new DocumentIngestionResponse(
                filename,
                enrichedChunks.size(),
                "SUCCESS"
        );
    }

    private List<Document> splitBySections(Document document) {

        String[] sections = document.getText()
                .split("(?m)(?=^#{2,6}[ \\t]+)");

        List<Document> allChunks = new ArrayList<>();

        for (String section : sections) {

            if (section.isBlank()) {
                continue;
            }

            String sectionTitle = extractSectionTitle(section);

            Document sectionDocument = new Document(
                    section,
                    Map.of("section", sectionTitle)
            );

            List<Document> sectionChunks =
                    textSplitter.apply(List.of(sectionDocument));

            allChunks.addAll(sectionChunks);
        }

        return allChunks;
    }

    private String extractSectionTitle(String section) {

        String firstLine = section.lines()
                .findFirst()
                .orElse("");

        if (firstLine.startsWith("#")) {
            return firstLine
                    .replaceFirst("^#{1,6}[ \\t]+", "")
                    .trim();
        }

        return "Preamble";
    }

    private List<String> splitIntoSentences(String content) {

        BreakIterator iterator =
                BreakIterator.getSentenceInstance(Locale.ENGLISH);

        iterator.setText(content);

        List<String> sentences = new ArrayList<>();

        int start = iterator.first();

        for (int end = iterator.next();
             end != BreakIterator.DONE;
             start = end, end = iterator.next()) {

            String sentence = content.substring(start, end);

            if (!sentence.isBlank()) {
                sentences.add(sentence);
            }
        }

        return sentences;
    }
    private List<Document> splitSemantically(Document document) {

        List<String> sentences =
                splitIntoSentences(document.getText());

        if (sentences.isEmpty()) {
            return List.of();
        }

        List<float[]> embeddings = new ArrayList<>();

        // Batch embedding pour limiter la taille des requetes
        int batchSize = 32;

        for (int i = 0; i < sentences.size(); i += batchSize) {
            int end = Math.min(i + batchSize, sentences.size());

            embeddings.addAll(
                    embeddingModel.embed(sentences.subList(i, end))
            );
        }

        List<Document> groups = new ArrayList<>();

        StringBuilder currentGroup = new StringBuilder(
                sentences.getFirst()
        );

        for (int i = 1; i < sentences.size(); i++) {

            double similarity = cosineSimilarity(
                    embeddings.get(i - 1),
                    embeddings.get(i)
            );

            if (similarity < 0.60) {

                groups.add(new Document(
                        currentGroup.toString(),
                        document.getMetadata()
                ));

                currentGroup.setLength(0);
            }

            currentGroup.append(sentences.get(i));
        }

        groups.add(new Document(
                currentGroup.toString(),
                document.getMetadata()
        ));

        // Respecter la taille cible de 500 tokens
        return textSplitter.apply(groups);
    }
    private double cosineSimilarity(float[] a, float[] b) {

        double dotProduct = 0;
        double normA = 0;
        double normB = 0;

        for (int i = 0; i < a.length; i++) {
            dotProduct += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }

        if (normA == 0 || normB == 0) {
            return 0;
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}