package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentIngestionResponse;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class DocumentIngestionService {

    private final VectorStore vectorStore;

    private final TokenTextSplitter textSplitter =
            TokenTextSplitter.builder()
                    .withChunkSize(300)
                    .build();

    public DocumentIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public DocumentIngestionResponse ingest(
            String filename,
            String content) {

        Document document = new Document(
                content,
                Map.of("source", filename)
        );

        List<Document> chunks = textSplitter.apply(
                List.of(document)
        );

        vectorStore.add(chunks);

        return new DocumentIngestionResponse(
                filename,
                chunks.size(),
                "SUCCESS"
        );
    }
}