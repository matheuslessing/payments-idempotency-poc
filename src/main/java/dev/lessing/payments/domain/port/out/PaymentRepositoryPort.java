package dev.lessing.payments.domain.port.out;

import dev.lessing.payments.domain.model.Payment;
import java.util.Optional;

public interface PaymentRepositoryPort {
    /**
     * Atomically inserts a new payment. Must throw {@link dev.lessing.payments.domain.exception.DuplicatePaymentException}
     * if a record with the same {@code idempotencyKey} already exists (enforced via unique index).
     */
    Payment insert(Payment payment);

    Payment save(Payment payment);

    Optional<Payment> findById(String paymentId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
}
