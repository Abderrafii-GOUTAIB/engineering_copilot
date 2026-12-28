package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.model.QueryMetadata;
import com.abderrafii.engineering_copilot.document.repository.SourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class QueryTransformationService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    QueryTransformationService.class
            );

    private final SourceRepository sourceRepository;
    private final LlmQueryMetadataExtractor llmExtractor;
    private final String mode;

    // Existing deterministic QASPER extraction pattern.
    private static final Pattern PAPER_QUERY_PATTERN =
            Pattern.compile(
                    "^\\s*In\\s+the\\s+paper\\s+\"([^\"]+)\"\\s*,\\s*(\\S.*)$",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL
            );

    public QueryTransformationService(
            SourceRepository sourceRepository,
            LlmQueryMetadataExtractor llmExtractor,
            @Value("${copilot.retrieval.query-transformation-mode:DETERMINISTIC}")
            String mode
    ) {
        this.sourceRepository = sourceRepository;
        this.llmExtractor = llmExtractor;
        this.mode = mode.trim().toUpperCase(Locale.ROOT);

        if (!this.mode.equals("DETERMINISTIC")
                && !this.mode.equals("LLM")) {
            throw new IllegalArgumentException(
                    "Unsupported query transformation mode: " + mode
            );
        }
    }

    public DocumentSearchRequest transform(
            DocumentSearchRequest request
    ) {

        // Preserve an explicit source filter.
        if (request.source() != null
                && !request.source().isBlank()) {
            return request;
        }

        if (request.query() == null
                || request.query().isBlank()) {
            return request;
        }

        // STEP 1: Select the extraction approach.
        QueryMetadata metadata = switch (mode) {
            case "LLM" -> extractWithLlm(request.query());
            case "DETERMINISTIC" ->
                    extractDeterministically(request.query());
            default -> throw new IllegalStateException(
                    "Unexpected mode"
            );
        };

        // STEP 2: Validate the extracted title.
        if (metadata == null
                || metadata.documentTitle() == null
                || metadata.documentTitle().isBlank()) {
            return request;
        }

        String title = metadata.documentTitle().trim();

        // The title must come from the original question.
        // Reject invented document references.
        if (!request.query().contains(title)) {
            return request;
        }

        // STEP 3: Resolve the actual source.
        String source = titleToSource(title);

        if (source.isBlank()
                || !sourceRepository.existsBySource(source)) {
            return request;
        }

        // STEP 4: Validate the extracted question.
        String question = metadata.question();

        // This experiment isolates metadata extraction.
        // Do not allow the LLM to rewrite the question yet.
        if (question == null
                || question.isBlank()
                || !request.query().contains(question.trim())) {
            question = request.query();
        }

        // STEP 5: Build the transformed request.
        return new DocumentSearchRequest(
                question.trim(),
                request.topK(),
                request.similarityThreshold(),
                source
        );
    }

    private QueryMetadata extractDeterministically(
            String query
    ) {

        var matcher = PAPER_QUERY_PATTERN.matcher(query);

        if (!matcher.matches()) {
            return null;
        }

        return new QueryMetadata(
                matcher.group(1).trim(),
                matcher.group(2).trim()
        );
    }

    private QueryMetadata extractWithLlm(String query) {

        try {
            return llmExtractor.extract(query);
        } catch (RuntimeException exception) {

            // Graceful fallback if the model call
            // or structured output conversion fails.
            log.warn(
                    "LLM metadata extraction failed: {}",
                    exception.getClass().getSimpleName()
            );

            return null;
        }
    }

    private String titleToSource(String title) {

        // Support an explicitly provided Markdown filename.
        if (title.toLowerCase(Locale.ROOT).endsWith(".md")) {
            return title;
        }

        // Preserve the existing QASPER filename convention.
        String slug = Normalizer.normalize(
                        title,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");

        return slug.isBlank() ? "" : slug + ".md";
    }
}