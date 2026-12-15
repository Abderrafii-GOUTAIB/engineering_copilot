package com.abderrafii.engineering_copilot.common.error;

import com.abderrafii.engineering_copilot.ai.error.AIException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AIException.class)
    public ResponseEntity<ErrorResponse> handleAIException(
            AIException exception) {

        return switch (exception.getFailureType()) {

            case TRANSIENT -> buildResponse(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_UNAVAILABLE",
                    "AI service is temporarily unavailable."
            );

            case TIMEOUT -> buildResponse(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "AI_TIMEOUT",
                    "AI service response timed out."
            );

            case INVALID_OUTPUT -> buildResponse(
                    HttpStatus.BAD_GATEWAY,
                    "AI_INVALID_OUTPUT",
                    "AI generated an invalid response."
            );

            case NON_RETRYABLE, UNKNOWN -> buildResponse(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "AI_PROCESSING_ERROR",
                    "Unable to process the AI request."
            );
        };
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message) {

        return ResponseEntity.status(status)
                .body(new ErrorResponse(
                        status.value(),
                        code,
                        message
                ));
    }
}