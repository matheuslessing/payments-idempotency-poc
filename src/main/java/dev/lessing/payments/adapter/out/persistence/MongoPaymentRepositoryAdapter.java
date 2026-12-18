package dev.lessing.payments.adapter.out.persistence;

import dev.lessing.payments.domain.exception.DuplicatePaymentException;
import dev.lessing.payments.domain.model.Payment;
import dev.lessing.payments.domain.port.out.PaymentRepositoryPort;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

@Component
public class MongoPaymentRepositoryAdapter implements PaymentRepositoryPort {

    private final SpringDataPaymentRepository repository;

    public MongoPaymentRepositoryAdapter(SpringDataPaymentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Payment insert(Payment payment) {
        try {
            // insert() always attempts a new document so MongoDB's unique index catches concurrent races atomically.
            return repository.insert(PaymentDocument.fromDomain(payment)).toDomain();
        } catch (DuplicateKeyException ex) {
            throw new DuplicatePaymentException(payment.idempotencyKey(), ex);
        }
    }

    @Override
    public Payment save(Payment payment) {
        return repository.save(PaymentDocument.fromDomain(payment)).toDomain();
    }

    @Override
    public Optional<Payment> findById(String paymentId) {
        return repository.findById(paymentId).map(PaymentDocument::toDomain);
    }

    @Override
    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        return repository.findByIdempotencyKey(idempotencyKey).map(PaymentDocument::toDomain);
    }
}
