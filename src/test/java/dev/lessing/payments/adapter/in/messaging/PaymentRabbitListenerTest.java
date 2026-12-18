package dev.lessing.payments.adapter.in.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.lessing.payments.adapter.out.messaging.PaymentRequestedEvent;
import dev.lessing.payments.domain.exception.NonRetryablePaymentException;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

class PaymentRabbitListenerTest {

    @Test
    void routesNonRetryableFailuresToDeadLetterQueueAndCleansMdc() {
        AtomicReference<String> observedCid = new AtomicReference<>();
        PaymentRabbitListener listener = new PaymentRabbitListener(paymentId -> {
            observedCid.set(MDC.get("correlationId"));
            throw new NonRetryablePaymentException("Invalid currency");
        });

        PaymentRequestedEvent event = new PaymentRequestedEvent("p-1", "k-1", "cid-99", 1000, "XXX", Instant.now());

        assertThatThrownBy(() -> listener.onPaymentRequested(event))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessageContaining("Invalid currency");

        assertThat(observedCid.get()).isEqualTo("cid-99");
        assertThat(MDC.get("correlationId")).isNull();
    }
}
