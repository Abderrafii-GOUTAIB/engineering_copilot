package com.abderrafii.engineering_copilot.document.config;

import com.abderrafii.engineering_copilot.document.service.DocumentIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "copilot.rag.dataset.auto-ingest",
        havingValue = "true"
)
public class DatasetStartupLoader implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(DatasetStartupLoader.class);

    private final DocumentIngestionService ingestionService;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;

    public DatasetStartupLoader(
            DocumentIngestionService ingestionService,
            JdbcTemplate jdbcTemplate,
            TransactionTemplate transactionTemplate) {

        this.ingestionService = ingestionService;
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {

        var resolver = new PathMatchingResourcePatternResolver();

        Resource[] resources = resolver.getResources(
                "classpath:dataset/corpus/*.md"
        );

        if (resources.length == 0) {
            throw new IllegalStateException("Dataset is empty");
        }

        for (Resource resource : resources) {

            String filename = resource.getFilename();

            String content = resource.getContentAsString(
                    StandardCharsets.UTF_8
            );

            if (filename == null || content.isBlank()) {
                throw new IllegalStateException(
                        "Invalid dataset document: " + filename
                );
            }

            transactionTemplate.executeWithoutResult(status -> {

                List<UUID> oldChunkIds = jdbcTemplate.queryForList(
                        """
                        SELECT id
                        FROM vector_store
                        WHERE metadata->>'source' = ?
                        """,
                        UUID.class,
                        filename
                );

                ingestionService.ingest(filename, content);

                for (UUID oldChunkId : oldChunkIds) {
                    jdbcTemplate.update(
                            "DELETE FROM vector_store WHERE id = ?",
                            oldChunkId
                    );
                }
            });

            log.info("Dataset document refreshed: {}", filename);
        }

        log.info(
                "Dataset ingestion completed | Documents: {}",
                resources.length
        );
    }
}