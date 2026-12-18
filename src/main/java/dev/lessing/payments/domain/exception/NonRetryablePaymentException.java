package dev.lessing.payments.domain.exception;

public class NonRetryablePaymentException extends RuntimeException {
    public NonRetryablePaymentException(String message) {
        super(message);
    }
}
