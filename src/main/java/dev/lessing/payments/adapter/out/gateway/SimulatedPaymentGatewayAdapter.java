package dev.lessing.payments.adapter.out.gateway;

import dev.lessing.payments.domain.exception.NonRetryablePaymentException;
import dev.lessing.payments.domain.model.Payment;
import dev.lessing.payments.domain.port.out.PaymentGatewayPort;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Deterministic stub simulating an external payment acquirer/processor.
 * Rejects unsupported currencies as non-retryable (routed straight to DLQ).
 */
@Component
public class SimulatedPaymentGatewayAdapter implements PaymentGatewayPort {

    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("BRL", "USD", "EUR");

    @Override
    public void authorize(Payment payment) {
        if (!SUPPORTED_CURRENCIES.contains(payment.currency())) {
            throw new NonRetryablePaymentException("Unsupported currency: " + payment.currency());
        }
    }
}
