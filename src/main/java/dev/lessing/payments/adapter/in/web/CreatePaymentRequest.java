package dev.lessing.payments.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreatePaymentRequest(
        @NotNull @Positive Long amountCents,
        @NotBlank @Size(min = 3, max = 3) String currency
) {
}
