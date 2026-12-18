package dev.lessing.payments.adapter.in.web;

import dev.lessing.payments.domain.model.Payment;
import dev.lessing.payments.domain.model.PaymentStatus;
import java.time.Instant;

public record PaymentResponse(
        String id,
        String idempotencyKey,
        String correlationId,
        long amountCents,
        String currency,
        PaymentStatus status,
        String failureReason,
        boolean idempotentReplay,
        Instant createdAt,
        Instant updatedAt
) {
    public static PaymentResponse from(Payment p, boolean replay) {
        return new PaymentResponse(
                p.id(),
                p.idempotencyKey(),
                p.correlationId(),
                p.amountCents(),
                p.currency(),
                p.status(),
                p.failureReason(),
                replay,
                p.createdAt(),
                p.updatedAt()
        );
    }
}
