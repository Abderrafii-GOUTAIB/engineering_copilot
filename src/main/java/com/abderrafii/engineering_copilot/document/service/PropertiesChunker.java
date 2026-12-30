package com.abderrafii.engineering_copilot.document.service;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringReader;
import java.util.*;

@Service
public class PropertiesChunker {

    public List<Document> split(
            Document document,
            Set<String> approvedKeys
    ) {

        // Do not automatically index every configuration value.
        if (approvedKeys == null || approvedKeys.isEmpty()) {
            throw new IllegalArgumentException(
                    "Approved configuration keys are required"
            );
        }

        Properties properties = new Properties();

        // 1. Parse the configuration using its native structure.
        try {
            properties.load(
                    new StringReader(document.getText())
            );
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Cannot parse configuration", e
            );
        }

        List<Document> chunks = new ArrayList<>();

        // 2. Discover approved configuration entries dynamically.
        for (String key :
                properties.stringPropertyNames()
                        .stream()
                        .sorted()
                        .toList()) {

            if (!approvedKeys.contains(key)) {
                continue;
            }

            String value = properties.getProperty(key);

            // 3. Enrich metadata.
            Map<String, Object> metadata =
                    new HashMap<>(document.getMetadata());

            metadata.put("content_type", "properties");
            metadata.put("symbol_kind", "CONFIG");
            metadata.put("config_key", key);

            // 4. Each approved key-value pair becomes one chunk.
            chunks.add(new Document(
                    key + "=" + value,
                    metadata
            ));
        }

        if (chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "No approved configuration entries found"
            );
        }

        return chunks;
    }
}