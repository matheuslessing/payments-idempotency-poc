package dev.lessing.payments.domain.port.in;

import dev.lessing.payments.domain.model.Payment;
import java.util.Optional;

public interface GetPaymentStatusUseCase {
    Optional<Payment> findById(String paymentId);
}
