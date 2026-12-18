package dev.lessing.payments.adapter.in.web;

import dev.lessing.payments.domain.model.PaymentSubmissionResult;
import dev.lessing.payments.domain.port.in.GetPaymentStatusUseCase;
import dev.lessing.payments.domain.port.in.SubmitPaymentUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final SubmitPaymentUseCase submitPayment;
    private final GetPaymentStatusUseCase getPaymentStatus;

    public PaymentController(SubmitPaymentUseCase submitPayment, GetPaymentStatusUseCase getPaymentStatus) {
        this.submitPayment = submitPayment;
        this.getPaymentStatus = getPaymentStatus;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader,
            @Valid @RequestBody CreatePaymentRequest request
    ) {
        String correlationId = (correlationIdHeader == null || correlationIdHeader.isBlank())
                ? UUID.randomUUID().toString()
                : correlationIdHeader.trim();

        try (MDC.MDCCloseable ignored = MDC.putCloseable("correlationId", correlationId)) {
            PaymentSubmissionResult result = submitPayment.submit(
                    new SubmitPaymentUseCase.Command(idempotencyKey, correlationId, request.amountCents(), request.currency())
            );
            HttpStatus status = result.duplicate() ? HttpStatus.OK : HttpStatus.ACCEPTED;
            return ResponseEntity.status(status)
                    .header("X-Correlation-Id", result.payment().correlationId())
                    .body(PaymentResponse.from(result.payment(), result.duplicate()));
        }
    }

    /**
     * Lightweight polling endpoint for clients waiting on asynchronous broker processing.
     */
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getById(@PathVariable String id) {
        return getPaymentStatus.findById(id)
                .map(payment -> ResponseEntity.ok(PaymentResponse.from(payment, false)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
