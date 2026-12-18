package dev.lessing.payments.domain.port.in;

import dev.lessing.payments.domain.model.PaymentSubmissionResult;

public interface SubmitPaymentUseCase {
    PaymentSubmissionResult submit(Command command);

    record Command(String idempotencyKey, String correlationId, long amountCents, String currency) {
    }
}
