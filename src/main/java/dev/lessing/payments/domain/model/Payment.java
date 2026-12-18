package dev.lessing.payments.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Payment(
        String id,
        String idempotencyKey,
        String correlationId,
        long amountCents,
        String currency,
        PaymentStatus status,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) {
    public static Payment createPending(String idempotencyKey, String correlationId, long amountCents, String currency) {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey is required");
        Objects.requireNonNull(correlationId, "correlationId is required");
        if (amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be positive");
        }
        Instant now = Instant.now();
        return new Payment(
                UUID.randomUUID().toString(),
                idempotencyKey.trim(),
                correlationId.trim(),
                amountCents,
                currency.trim().toUpperCase(),
                PaymentStatus.PENDING,
                null,
                now,
                now
        );
    }

    public Payment markAuthorized() {
        return new Payment(id, idempotencyKey, correlationId, amountCents, currency, PaymentStatus.AUTHORIZED, null, createdAt, Instant.now());
    }

    public Payment markFailed(String reason) {
        return new Payment(id, idempotencyKey, correlationId, amountCents, currency, PaymentStatus.FAILED, reason, createdAt, Instant.now());
    }
}
