package com.abderrafii.engineering_copilot.document.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JavaCodeChunkerTest {

    private final JavaCodeChunker chunker =
            new JavaCodeChunker();

    @Test
    void shouldExtractDifferentJavaDeclarations() {

        String content = """
                package com.example.payment;

                public class PaymentService {

                    private int maxRetries = 3;

                    public PaymentService() {
                    }

                    public void process() {
                    }
                }
                """;

        var chunks = chunker.split(
                new Document(
                        content,
                        Map.of("source", "PaymentService.java")
                )
        );

        assertEquals(4, chunks.size());

        assertEquals(
                ListOfKinds(),
                chunks.stream()
                        .map(chunk -> chunk.getMetadata()
                                .get("symbol_kind"))
                        .toList()
        );

        assertTrue(chunks.get(1).getText()
                .contains("maxRetries = 3"));

        chunks.forEach(chunk -> {
            System.out.println(chunk.getMetadata());
            System.out.println(chunk.getText());
        });
    }

    @Test
    void shouldSupportDifferentProjectsDynamically() {

        var chunks = chunker.split(new Document("""
                public class EmployeeManager {
                    public void recruit() {}
                }
                """));

        assertEquals(2, chunks.size());

        assertEquals(
                "recruit",
                chunks.get(1).getMetadata().get("method_name")
        );
    }

    @Test
    void shouldPreserveClassContainingOnlyConstants() {

        var chunks = chunker.split(new Document("""
                public class PaymentConfig {
                    public static final int MAX_RETRIES = 3;
                }
                """));

        assertEquals(2, chunks.size());

        assertEquals(
                "FIELD",
                chunks.get(1).getMetadata().get("symbol_kind")
        );
    }

    @Test
    void shouldRejectInvalidJavaSource() {

        assertThrows(
                IllegalArgumentException.class,
                () -> chunker.split(new Document(
                        "public class Broken {"
                ))
        );
    }

    private java.util.List<String> ListOfKinds() {
        return java.util.List.of(
                "TYPE",
                "FIELD",
                "CONSTRUCTOR",
                "METHOD"
        );
    }
}