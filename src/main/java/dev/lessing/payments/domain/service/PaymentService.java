package dev.lessing.payments.domain.service;

import dev.lessing.payments.domain.exception.DuplicatePaymentException;
import dev.lessing.payments.domain.exception.NonRetryablePaymentException;
import dev.lessing.payments.domain.model.Payment;
import dev.lessing.payments.domain.model.PaymentSubmissionResult;
import dev.lessing.payments.domain.port.in.GetPaymentStatusUseCase;
import dev.lessing.payments.domain.port.in.ProcessPaymentUseCase;
import dev.lessing.payments.domain.port.in.SubmitPaymentUseCase;
import dev.lessing.payments.domain.port.out.PaymentEventPublisherPort;
import dev.lessing.payments.domain.port.out.PaymentGatewayPort;
import dev.lessing.payments.domain.port.out.PaymentRepositoryPort;
import java.util.Optional;

public class PaymentService implements SubmitPaymentUseCase, ProcessPaymentUseCase, GetPaymentStatusUseCase {

    private final PaymentRepositoryPort repository;
    private final PaymentEventPublisherPort eventPublisher;
    private final PaymentGatewayPort gateway;

    public PaymentService(
            PaymentRepositoryPort repository,
            PaymentEventPublisherPort eventPublisher,
            PaymentGatewayPort gateway
    ) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.gateway = gateway;
    }

    @Override
    public PaymentSubmissionResult submit(Command command) {
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }
        String key = command.idempotencyKey().trim();
        Payment candidate = Payment.createPending(key, command.correlationId(), command.amountCents(), command.currency());

        try {
            Payment inserted = repository.insert(candidate);
            eventPublisher.publishRequested(inserted);
            return new PaymentSubmissionResult(inserted, false);
        } catch (DuplicatePaymentException duplicate) {
            Payment existing = repository.findByIdempotencyKey(key)
                    .orElseThrow(() -> new IllegalStateException("Duplicate key detected but payment not found: " + key, duplicate));
            return new PaymentSubmissionResult(existing, true);
        }
    }

    @Override
    public Payment process(String paymentId) {
        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new NonRetryablePaymentException("Payment not found: " + paymentId));

        // Idempotent consumer guard: broker redeliveries of terminal payments are safely ignored.
        if (payment.status().isTerminal()) {
            return payment;
        }

        try {
            gateway.authorize(payment);
            return repository.save(payment.markAuthorized());
        } catch (NonRetryablePaymentException ex) {
            repository.save(payment.markFailed(ex.getMessage()));
            throw ex;
        }
    }

    @Override
    public Optional<Payment> findById(String paymentId) {
        return repository.findById(paymentId);
    }
}
