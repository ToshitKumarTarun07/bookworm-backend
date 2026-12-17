package com.bookworm.common;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public record ErrorResponse(
        OffsetDateTime timestamp, int status, String code, String message, String path, Object details) {

    public static ErrorResponse of(int status, String code, String message, String path, Object details) {
        return new ErrorResponse(OffsetDateTime.now(ZoneOffset.UTC), status, code, message, path, details);
    }
}
