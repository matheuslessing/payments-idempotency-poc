package dev.lessing.payments.adapter.out.messaging;

import java.time.Instant;

public record PaymentRequestedEvent(
        String paymentId,
        String idempotencyKey,
        String correlationId,
        long amountCents,
        String currency,
        Instant occurredAt
) {
}
