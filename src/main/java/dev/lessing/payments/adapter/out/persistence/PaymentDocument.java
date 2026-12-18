package dev.lessing.payments.adapter.out.persistence;

import dev.lessing.payments.domain.model.Payment;
import dev.lessing.payments.domain.model.PaymentStatus;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "payments")
public class PaymentDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private String idempotencyKey;

    @Indexed
    private String correlationId;

    private long amountCents;
    private String currency;
    private PaymentStatus status;
    private String failureReason;
    private Instant createdAt;
    private Instant updatedAt;

    public PaymentDocument() {
    }

    public PaymentDocument(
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
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.correlationId = correlationId;
        this.amountCents = amountCents;
        this.currency = currency;
        this.status = status;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static PaymentDocument fromDomain(Payment p) {
        return new PaymentDocument(
                p.id(), p.idempotencyKey(), p.correlationId(),
                p.amountCents(), p.currency(), p.status(),
                p.failureReason(), p.createdAt(), p.updatedAt()
        );
    }

    public Payment toDomain() {
        return new Payment(id, idempotencyKey, correlationId, amountCents, currency, status, failureReason, createdAt, updatedAt);
    }
}
