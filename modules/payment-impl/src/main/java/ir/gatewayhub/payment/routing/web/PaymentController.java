package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.routing.web.dto.CreatePaymentRequest;
import ir.gatewayhub.payment.routing.web.dto.CreatePaymentResponse;
import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.services.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    record CreateRequest(
            @NotBlank @Size(max = 64) String orderId,
            @NotNull @Positive @Digits(integer = 18, fraction = 0) BigDecimal amount,
            @NotNull Currency currency,
            @NotBlank @Size(max = 2048) @URL(regexp = "^https?://.*") String callbackUrl) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatePaymentResponse create(@RequestHeader("X-Gateway-Id") Long gatewayId,
                                        @Valid @RequestBody CreatePaymentRequest request) {
        return CreatePaymentResponse.from(service.create(gatewayId, request.orderId(), request.amount(),
                request.currency(), request.callbackUrl()));
    }


}
