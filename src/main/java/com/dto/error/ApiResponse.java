package com.dto.error;

import java.time.Instant;

public record ApiResponse<T>(Instant timeStamp, T data, ApiError error) {

    public static <T> ApiResponse<T> success(Instant timeStamp, T data) {
        return new ApiResponse<>(timeStamp, data, null);
    }

    public static ApiResponse<Void> failure(Instant timeStamp, ApiError error) {
        return new ApiResponse<>(timeStamp, null, error);
    }
}
