package com.estudo.orderservice.exception;

public class ProductIntegrationException extends RuntimeException {

    public enum Reason {
        PRODUCT_NOT_FOUND,
        SERVICE_UNAVAILABLE,
        INVALID_RESPONSE,
        REQUEST_FAILED
    }

    private final Reason reason;

    public ProductIntegrationException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
