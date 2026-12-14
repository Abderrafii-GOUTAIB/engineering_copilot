package com.abderrafii.engineering_copilot.ai.validation;

import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;
import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Component
public class TokenBudgetValidator {

    private final TokenCountEstimator estimator =
            new JTokkitTokenCountEstimator();

    private final int maxInputTokens;

    public TokenBudgetValidator(
            @Value("${copilot.ai.max-input-tokens}")
            int maxInputTokens) {
        this.maxInputTokens = maxInputTokens;
    }

    public void validate(String input) {

        int estimatedTokens = estimator.estimate(input);

        if (estimatedTokens > maxInputTokens) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Input token budget exceeded"
            );
        }
    }
}