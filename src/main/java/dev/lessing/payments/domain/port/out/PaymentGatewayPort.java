package dev.lessing.payments.domain.port.out;

import dev.lessing.payments.domain.model.Payment;

public interface PaymentGatewayPort {
    void authorize(Payment payment);
}
