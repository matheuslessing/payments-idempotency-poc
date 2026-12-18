package dev.lessing.payments.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SpringDataPaymentRepository extends MongoRepository<PaymentDocument, String> {
    Optional<PaymentDocument> findByIdempotencyKey(String idempotencyKey);
}
