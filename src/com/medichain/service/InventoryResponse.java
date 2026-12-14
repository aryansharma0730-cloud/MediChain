package com.medichain.service;

import java.time.Instant;

public class InventoryResponse<T> {
    private final boolean success;
    private final String message;
    private final T data;
    private final long timestamp;

    public InventoryResponse(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.timestamp = Instant.now().toEpochMilli();
    }

    public static <E> InventoryResponse<E> success(String message, E data) {
        return new InventoryResponse<>(true, message, data);
    }

    public static <E> InventoryResponse<E> failure(String message) {
        return new InventoryResponse<>(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("InventoryResponse{success=%b, message='%s', data=%s, timestamp=%d}",
                success, message, data, timestamp);
    }
}
