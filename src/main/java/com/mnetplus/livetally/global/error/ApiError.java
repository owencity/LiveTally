package com.mnetplus.livetally.global.error;

import java.time.OffsetDateTime;

/** 일관된 에러 응답 본문. */
public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String code,
        String message,
        String path
) {
    public static ApiError of(int status, String code, String message, String path) {
        return new ApiError(OffsetDateTime.now(), status, code, message, path);
    }
}
