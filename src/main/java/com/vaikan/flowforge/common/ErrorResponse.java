package com.vaikan.flowforge.common;

import java.time.OffsetDateTime;
import java.util.List;

public record ErrorResponse(
    boolean success,
    String code,
    String message,
    List<String> details,
    OffsetDateTime timestamp
) {

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(false, code, message, List.of(), OffsetDateTime.now());
    }

    public static ErrorResponse of(String code, String message, List<String> details) {
        return new ErrorResponse(false, code, message, details, OffsetDateTime.now());
    }
}
