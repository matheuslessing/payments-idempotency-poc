package dev.lessing.payments.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.lessing.payments.domain.exception.DuplicatePaymentException;
import dev.lessing.payments.domain.exception.NonRetryablePaymentException;
import dev.lessing.payments.domain.model.Payment;
import dev.lessing.payments.domain.model.PaymentStatus;
import dev.lessing.payments.domain.model.PaymentSubmissionResult;
import dev.lessing.payments.domain.port.in.SubmitPaymentUseCase;
import dev.lessing.payments.domain.port.out.PaymentRepositoryPort;
import dev.lessing.payments.domain.service.PaymentService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PaymentServiceTest {

    private InMemoryPaymentRepository repository;
    private List<Payment> publishedEvents;
    private AtomicInteger gatewayCalls;
    private PaymentService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPaymentRepository();
        publishedEvents = new ArrayList<>();
        gatewayCalls = new AtomicInteger();
        service = new PaymentService(repository, publishedEvents::add, payment -> {
            gatewayCalls.incrementAndGet();
            if ("XXX".equals(payment.currency())) {
                throw new NonRetryablePaymentException("Unsupported currency: XXX");
            }
        });
    }

    @Test
    void submitCreatesPendingPaymentAndPublishesOnce() {
        PaymentSubmissionResult result = service.submit(
                new SubmitPaymentUseCase.Command("key-1", "cid-1", 4990, "brl")
        );

        assertThat(result.duplicate()).isFalse();
        assertThat(result.payment().status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(result.payment().currency()).isEqualTo("BRL");
        assertThat(publishedEvents).hasSize(1);
    }

    @Test
    void duplicateIdempotencyKeyReturnsExistingWithoutRepublishing() {
        PaymentSubmissionResult first = service.submit(
                new SubmitPaymentUseCase.Command("key-race", "cid-1", 1000, "BRL")
        );
        PaymentSubmissionResult second = service.submit(
                new SubmitPaymentUseCase.Command("key-race", "cid-2", 1000, "BRL")
        );

        assertThat(second.duplicate()).isTrue();
        assertThat(second.payment().id()).isEqualTo(first.payment().id());
        assertThat(second.payment().correlationId()).isEqualTo("cid-1");
        assertThat(publishedEvents).hasSize(1);
    }

    @Test
    void processAuthorizesPendingAndIgnoresRedeliveryOfTerminalPayment() {
        Payment created = service.submit(
                new SubmitPaymentUseCase.Command("key-2", "cid-2", 2500, "BRL")
        ).payment();

        Payment processed = service.process(created.id());
        assertThat(processed.status()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(gatewayCalls.get()).isEqualTo(1);

        // Simulated RabbitMQ at-least-once redelivery
        Payment redelivered = service.process(created.id());
        assertThat(redelivered.status()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(gatewayCalls.get()).isEqualTo(1);
    }

    @Test
    void processMarksPaymentFailedOnNonRetryableError() {
        Payment created = service.submit(
                new SubmitPaymentUseCase.Command("key-3", "cid-3", 500, "XXX")
        ).payment();

        assertThatThrownBy(() -> service.process(created.id()))
                .isInstanceOf(NonRetryablePaymentException.class)
                .hasMessageContaining("XXX");

        assertThat(repository.findById(created.id())).get()
                .extracting(Payment::status, Payment::failureReason)
                .containsExactly(PaymentStatus.FAILED, "Unsupported currency: XXX");
    }

    private static final class InMemoryPaymentRepository implements PaymentRepositoryPort {
        private final Map<String, Payment> byId = new ConcurrentHashMap<>();
        private final Map<String, Payment> byKey = new ConcurrentHashMap<>();

        @Override
        public Payment insert(Payment payment) {
            Payment previous = byKey.putIfAbsent(payment.idempotencyKey(), payment);
            if (previous != null) {
                throw new DuplicatePaymentException(payment.idempotencyKey(), null);
            }
            byId.put(payment.id(), payment);
            return payment;
        }

        @Override
        public Payment save(Payment payment) {
            byId.put(payment.id(), payment);
            byKey.put(payment.idempotencyKey(), payment);
            return payment;
        }

        @Override
        public Optional<Payment> findById(String paymentId) {
            return Optional.ofNullable(byId.get(paymentId));
        }

        @Override
        public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
            return Optional.ofNullable(byKey.get(idempotencyKey));
        }
    }
}
