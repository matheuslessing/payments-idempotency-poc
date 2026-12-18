package dev.lessing.payments.domain.port.out;

import dev.lessing.payments.domain.model.Payment;

public interface PaymentEventPublisherPort {
    void publishRequested(Payment payment);
}
