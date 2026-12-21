package com.abderrafii.engineering_copilot.document.controller;

import com.abderrafii.engineering_copilot.document.model.DocumentIngestionResponse;
import com.abderrafii.engineering_copilot.document.service.DocumentIngestionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/documents")
public class DocumentIngestionController {

    private final DocumentIngestionService ingestionService;

    public DocumentIngestionController(
            DocumentIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping(
            value = "/ingest",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public List<DocumentIngestionResponse> ingest(
            @RequestParam("files") List<MultipartFile> files)
            throws IOException {

        List<DocumentIngestionResponse> responses =
                new ArrayList<>();

        for (MultipartFile file : files) {
            responses.add(ingestFile(file));
        }

        return responses;
    }

    private DocumentIngestionResponse ingestFile(
            MultipartFile file) throws IOException {

        String filename = file.getOriginalFilename();

        if (file.isEmpty() || filename == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File is empty or invalid"
            );
        }

        String extension = filename.toLowerCase(Locale.ROOT);

        if (!extension.endsWith(".md")
                && !extension.endsWith(".txt")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported file format"
            );
        }

        String content = new String(
                file.getBytes(),
                StandardCharsets.UTF_8
        );

        if (content.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document content is empty"
            );
        }

        return ingestionService.ingest(filename, content);
    }
}