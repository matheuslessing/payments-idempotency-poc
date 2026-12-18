package dev.lessing.payments.domain.model;

public enum PaymentStatus {
    PENDING,
    AUTHORIZED,
    FAILED;

    public boolean isTerminal() {
        return this == AUTHORIZED || this == FAILED;
    }
}
