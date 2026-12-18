package dev.lessing.payments.domain.model;

public record PaymentSubmissionResult(Payment payment, boolean duplicate) {
}
