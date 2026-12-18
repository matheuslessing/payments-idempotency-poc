package dev.lessing.payments.adapter.out.messaging;

import dev.lessing.payments.domain.model.Payment;
import dev.lessing.payments.domain.port.out.PaymentEventPublisherPort;
import java.time.Instant;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitPaymentEventPublisher implements PaymentEventPublisherPort {

    private final RabbitTemplate rabbitTemplate;

    public RabbitPaymentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publishRequested(Payment payment) {
        PaymentRequestedEvent event = new PaymentRequestedEvent(
                payment.id(),
                payment.idempotencyKey(),
                payment.correlationId(),
                payment.amountCents(),
                payment.currency(),
                Instant.now()
        );
        rabbitTemplate.convertAndSend(RabbitConfig.PAYMENTS_EXCHANGE, RabbitConfig.PAYMENTS_ROUTING_KEY, event, msg -> {
            msg.getMessageProperties().setCorrelationId(payment.correlationId());
            msg.getMessageProperties().setHeader("Idempotency-Key", payment.idempotencyKey());
            return msg;
        });
    }
}
