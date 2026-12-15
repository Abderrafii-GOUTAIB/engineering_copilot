package com.abderrafii.engineering_copilot.ai.error;

import com.anthropic.errors.*;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.TimeoutException;

@Component
public class AIFailureClassifier {

    public AIFailureType classify(Throwable exception) {

        if (isTimeout(exception)) {
            return AIFailureType.TIMEOUT;
        }

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof RateLimitException
                    || cause instanceof InternalServerException
                    || cause instanceof AnthropicIoException) {
                return AIFailureType.TRANSIENT;
            }

            if (cause instanceof UnauthorizedException
                    || cause instanceof BadRequestException
                    || cause instanceof PermissionDeniedException) {
                return AIFailureType.NON_RETRYABLE;
            }

            if (cause instanceof JacksonException) {
                return AIFailureType.INVALID_OUTPUT;
            }

            if (cause instanceof java.net.SocketTimeoutException
                    || cause instanceof java.net.http.HttpTimeoutException
                    || cause instanceof java.util.concurrent.TimeoutException) {
                return AIFailureType.TIMEOUT;
            }

            cause = cause.getCause();
        }

        return AIFailureType.UNKNOWN;
    }

    private boolean isTimeout(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof SocketTimeoutException
                    || cause instanceof HttpTimeoutException
                    || cause instanceof TimeoutException
                    || (cause instanceof InterruptedIOException
                    && "timeout".equalsIgnoreCase(cause.getMessage()))) {

                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }
}