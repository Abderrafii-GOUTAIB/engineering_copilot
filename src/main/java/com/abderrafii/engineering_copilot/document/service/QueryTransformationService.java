package com.abderrafii.engineering_copilot.document.service;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.repository.SourceRepository;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class QueryTransformationService {

    private final SourceRepository sourceRepository;

    // Expected QASPER question format:
    // In the paper "TITLE", QUESTION
    private static final Pattern PAPER_QUERY_PATTERN =
            Pattern.compile(
                    "^\\s*In\\s+the\\s+paper\\s+\"([^\"]+)\"\\s*,\\s*(\\S.*)$",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL
            );

    public QueryTransformationService(
            SourceRepository sourceRepository
    ) {
        this.sourceRepository = sourceRepository;
    }

    public DocumentSearchRequest transform(
            DocumentSearchRequest request
    ) {

        // Respect a source explicitly provided by the caller.
        if (request.source() != null
                && !request.source().isBlank()) {
            return request;
        }

        // Keep the original request if no query is available.
        if (request.query() == null
                || request.query().isBlank()) {
            return request;
        }

        var matcher = PAPER_QUERY_PATTERN.matcher(
                request.query()
        );

        // Fallback for natural questions without a paper title.
        if (!matcher.matches()) {
            return request;
        }

        // Extract the document title.
        String title = matcher.group(1).trim();

        // Extract the actual information request.
        String question = matcher.group(2).trim();

        // Convert the title into the expected markdown filename.
        String source = titleToSource(title);

        // Never apply a guessed source that does not exist.
        if (source.isBlank()
                || !sourceRepository.existsBySource(source)) {
            return request;
        }

        // Preserve the original retrieval configuration.
        return new DocumentSearchRequest(
                question,
                request.topK(),
                request.similarityThreshold(),
                source
        );
    }

    private String titleToSource(String title) {

        // Normalize accents and special characters.
        String slug = Normalizer.normalize(
                        title,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)

                // Replace punctuation and spaces with hyphens.
                .replaceAll("[^a-z0-9]+", "-")

                // Remove leading and trailing hyphens.
                .replaceAll("^-+|-+$", "");

        if (slug.isBlank()) {
            return "";
        }

        return slug + ".md";
    }
}