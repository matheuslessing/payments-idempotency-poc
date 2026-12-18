package dev.lessing.payments.adapter.out.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String PAYMENTS_EXCHANGE = "payments.exchange";
    public static final String PAYMENTS_QUEUE = "payments.requested.queue";
    public static final String PAYMENTS_ROUTING_KEY = "payment.requested";

    public static final String PAYMENTS_DLX = "payments.dlx";
    public static final String PAYMENTS_DLQ = "payments.requested.dlq";
    public static final String PAYMENTS_DLQ_ROUTING_KEY = "payment.requested.dlq";

    @Bean
    DirectExchange paymentsExchange() {
        return new DirectExchange(PAYMENTS_EXCHANGE, true, false);
    }

    @Bean
    DirectExchange paymentsDeadLetterExchange() {
        return new DirectExchange(PAYMENTS_DLX, true, false);
    }

    @Bean
    Queue paymentsRequestedQueue() {
        return QueueBuilder.durable(PAYMENTS_QUEUE)
                .withArgument("x-dead-letter-exchange", PAYMENTS_DLX)
                .withArgument("x-dead-letter-routing-key", PAYMENTS_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    Queue paymentsDeadLetterQueue() {
        return QueueBuilder.durable(PAYMENTS_DLQ).build();
    }

    @Bean
    Binding paymentsBinding(Queue paymentsRequestedQueue, DirectExchange paymentsExchange) {
        return BindingBuilder.bind(paymentsRequestedQueue).to(paymentsExchange).with(PAYMENTS_ROUTING_KEY);
    }

    @Bean
    Binding paymentsDeadLetterBinding(Queue paymentsDeadLetterQueue, DirectExchange paymentsDeadLetterExchange) {
        return BindingBuilder.bind(paymentsDeadLetterQueue).to(paymentsDeadLetterExchange).with(PAYMENTS_DLQ_ROUTING_KEY);
    }

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
