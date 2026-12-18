package dev.lessing.payments.domain.exception;

public class DuplicatePaymentException extends RuntimeException {
    private final String idempotencyKey;

    public DuplicatePaymentException(String idempotencyKey, Throwable cause) {
        super("Payment already exists for idempotencyKey=" + idempotencyKey, cause);
        this.idempotencyKey = idempotencyKey;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }
}
