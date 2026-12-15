package com.abderrafii.engineering_copilot.requirement.integTest;

import com.abderrafii.engineering_copilot.ai.error.AIException;
import com.abderrafii.engineering_copilot.ai.error.AIFailureType;
import com.abderrafii.engineering_copilot.requirement.service.RequirementAnalysisService;
import com.github.tomakehurst.wiremock.WireMockServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RequirementTimeoutIT {

    private static final WireMockServer wireMock =
            new WireMockServer(0);

    static {
        wireMock.start();
    }

    @Autowired
    private RequirementAnalysisService service;

    @DynamicPropertySource
    static void configureProperties(
            DynamicPropertyRegistry registry) {

        registry.add(
                "spring.ai.anthropic.base-url",
                wireMock::baseUrl
        );

        registry.add(
                "spring.ai.anthropic.api-key",
                () -> "test-api-key"
        );

        registry.add(
                "spring.ai.anthropic.max-retries",
                () -> 0
        );

        registry.add(
                "spring.ai.anthropic.timeout",
                () -> "1s"
        );
    }

    @AfterAll
    static void stopServer() {
        wireMock.stop();
    }

    @Test
    void shouldClassifyProviderTimeout() {

        wireMock.stubFor(
                post(urlPathEqualTo("/v1/messages"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withFixedDelay(5000)
                        )
        );

        AIException exception = assertThrows(
                AIException.class,
                () -> service.analyze(
                        "Add a new payment method."
                )
        );

        assertEquals(
                AIFailureType.TIMEOUT,
                exception.getFailureType()
        );

        wireMock.verify(
                1,
                postRequestedFor(
                        urlPathEqualTo("/v1/messages")
                )
        );
    }
}