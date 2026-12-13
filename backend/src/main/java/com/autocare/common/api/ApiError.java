package com.autocare.common.api;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        boolean success,
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        Map<String, String> validationErrors
) {
    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(false, status, error, message, path, Instant.now(), null);
    }

    public static ApiError validation(int status, String message, String path, Map<String, String> validationErrors) {
        return new ApiError(false, status, "Validation Failed", message, path, Instant.now(), validationErrors);
    }
}
