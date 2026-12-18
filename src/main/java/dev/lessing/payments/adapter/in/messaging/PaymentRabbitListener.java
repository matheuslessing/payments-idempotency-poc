package dev.lessing.payments.adapter.in.messaging;

import dev.lessing.payments.adapter.out.messaging.PaymentRequestedEvent;
import dev.lessing.payments.adapter.out.messaging.RabbitConfig;
import dev.lessing.payments.domain.exception.NonRetryablePaymentException;
import dev.lessing.payments.domain.port.in.ProcessPaymentUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentRabbitListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentRabbitListener.class);
    private final ProcessPaymentUseCase processPayment;

    public PaymentRabbitListener(ProcessPaymentUseCase processPayment) {
        this.processPayment = processPayment;
    }

    @RabbitListener(queues = RabbitConfig.PAYMENTS_QUEUE)
    public void onPaymentRequested(PaymentRequestedEvent event) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable("correlationId", event.correlationId())) {
            log.info("Processing paymentId={} idempotencyKey={}", event.paymentId(), event.idempotencyKey());
            processPayment.process(event.paymentId());
        } catch (NonRetryablePaymentException ex) {
            log.warn("Non-retryable failure for paymentId={}: routing to DLQ", event.paymentId(), ex);
            throw new AmqpRejectAndDontRequeueException(ex.getMessage(), ex);
        }
    }
}
