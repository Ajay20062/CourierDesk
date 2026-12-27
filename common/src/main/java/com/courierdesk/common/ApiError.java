package com.courierdesk.common;

import java.util.Map;
import org.slf4j.MDC;

public record ApiError(String code, String message, String requestId, Map<String, String> fields) {
    public static ApiError of(String code, String message) {
        return new ApiError(code, message, MDC.get("requestId"), Map.of());
    }
}
