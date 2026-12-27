package com.courierdesk.courier;

public class CourierException extends RuntimeException {
    private final boolean rejected;

    public CourierException(String message, boolean rejected) {
        super(message);
        this.rejected = rejected;
    }

    /** True for a 4xx reply: do not retry. False for 5xx, timeout or network error. */
    public boolean rejected() { return rejected; }
}
