package com.abderrafii.engineering_copilot.document.service;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.*;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class JavaCodeChunker {

    public List<Document> split(Document document) {

        // 1. Parse using the parser's supported fallback language level.
        var parser = new JavaParser(
                new ParserConfiguration()
                        .setLanguageLevel(
                                ParserConfiguration.LanguageLevel.CURRENT
                        )
        );

        var result = parser.parse(document.getText());

        if (!result.isSuccessful()) {
            throw new IllegalArgumentException(
                    "Invalid Java source: " + result.getProblems()
            );
        }

        CompilationUnit ast = result.getResult().orElseThrow();

        String packageName = ast.getPackageDeclaration()
                .map(declaration -> declaration.getNameAsString())
                .orElse("");

        List<Document> chunks = new ArrayList<>();

        // 2. Discover every named Java type dynamically.
        for (TypeDeclaration<?> type :
                ast.findAll(TypeDeclaration.class)) {

            String className = type.getNameAsString();

            // 3. Create a class-level declaration chunk.
            // Remove members from a copy to avoid indexing all
            // method bodies again inside the class chunk.
            var typeHeader = type.clone();
            typeHeader.getMembers().clear();

            chunks.add(createChunk(
                    document,
                    type,
                    typeHeader.toString(),
                    packageName,
                    className,
                    "TYPE",
                    className
            ));

            // 4. Process the members directly declared by this type.
            for (var member : type.getMembers()) {

                // Method declaration.
                if (member instanceof MethodDeclaration method) {

                    chunks.add(createChunk(
                            document,
                            method,
                            method.toString(),
                            packageName,
                            className,
                            "METHOD",
                            method.getNameAsString()
                    ));
                }

                // Field or constant declaration.
                else if (member instanceof FieldDeclaration field) {

                    String fieldNames = field.getVariables()
                            .stream()
                            .map(variable -> variable.getNameAsString())
                            .collect(Collectors.joining(","));

                    chunks.add(createChunk(
                            document,
                            field,
                            field.toString(),
                            packageName,
                            className,
                            "FIELD",
                            fieldNames
                    ));
                }

                // Constructor declaration.
                else if (member instanceof ConstructorDeclaration constructor) {

                    chunks.add(createChunk(
                            document,
                            constructor,
                            constructor.toString(),
                            packageName,
                            className,
                            "CONSTRUCTOR",
                            constructor.getNameAsString()
                    ));
                }
            }
        }

        // 5. Preserve files without named type declarations.
        if (chunks.isEmpty()) {

            Map<String, Object> metadata =
                    new HashMap<>(document.getMetadata());

            metadata.put("content_type", "java");
            metadata.put("symbol_kind", "FILE");
            metadata.put("package", packageName);

            chunks.add(new Document(
                    document.getText(),
                    metadata
            ));
        }

        return chunks;
    }

    // Common chunk creation for every Java declaration.
    private Document createChunk(
            Document document,
            Node node,
            String code,
            String packageName,
            String className,
            String symbolKind,
            String symbolName
    ) {

        Map<String, Object> metadata =
                new HashMap<>(document.getMetadata());

        metadata.put("content_type", "java");
        metadata.put("package", packageName);
        metadata.put("class_name", className);

        // Generic metadata for different code elements.
        metadata.put("symbol_kind", symbolKind);
        metadata.put("symbol_name", symbolName);

        // Preserve existing method metadata.
        if (node instanceof MethodDeclaration method) {

            metadata.put("method_name", symbolName);
            metadata.put(
                    "method_signature",
                    method.getSignature().asString()
            );
        }

        // Preserve original source positions.
        node.getRange().ifPresent(range -> {
            metadata.put("start_line", range.begin.line);
            metadata.put("end_line", range.end.line);
        });

        // Add context to the text that will be embedded.
        String content = """
                // Package: %s
                // Class: %s
                %s
                """.formatted(packageName, className, code);

        return new Document(content, metadata);
    }
}