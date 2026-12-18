package dev.lessing.payments.domain.port.in;

import dev.lessing.payments.domain.model.Payment;

public interface ProcessPaymentUseCase {
    Payment process(String paymentId);
}
