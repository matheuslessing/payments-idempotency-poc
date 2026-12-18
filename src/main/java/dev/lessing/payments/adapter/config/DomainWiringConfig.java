package dev.lessing.payments.adapter.config;

import dev.lessing.payments.domain.port.out.PaymentEventPublisherPort;
import dev.lessing.payments.domain.port.out.PaymentGatewayPort;
import dev.lessing.payments.domain.port.out.PaymentRepositoryPort;
import dev.lessing.payments.domain.service.PaymentService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Keeps the domain package completely free of Spring annotations.
 */
@Configuration
public class DomainWiringConfig {

    @Bean
    PaymentService paymentService(
            PaymentRepositoryPort repository,
            PaymentEventPublisherPort eventPublisher,
            PaymentGatewayPort gateway
    ) {
        return new PaymentService(repository, eventPublisher, gateway);
    }
}
