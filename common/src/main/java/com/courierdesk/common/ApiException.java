package com.courierdesk.common;

public class ApiException extends RuntimeException {
    private final int status;
    private final String code;

    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int status() { return status; }
    public String code() { return code; }

    public static ApiException badRequest(String code, String msg) { return new ApiException(400, code, msg); }
    public static ApiException notFound(String what) { return new ApiException(404, "NOT_FOUND", what + " not found"); }
    public static ApiException conflict(String code, String msg) { return new ApiException(409, code, msg); }
    public static ApiException unavailable(String msg) { return new ApiException(503, "SERVICE_UNAVAILABLE", msg); }
}
