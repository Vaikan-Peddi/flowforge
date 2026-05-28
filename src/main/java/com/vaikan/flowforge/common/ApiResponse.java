package com.vaikan.flowforge.common;

import java.time.OffsetDateTime;

public record ApiResponse<T>(
    boolean success,
    T data,
    String message,
    OffsetDateTime timestamp
) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null, OffsetDateTime.now());
    }

    public static <T> ApiResponse<T> message(String message) {
        return new ApiResponse<>(true, null, message, OffsetDateTime.now());
    }
}
