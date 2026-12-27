package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.gatewayauth.GatewayAuthFilter;
import ir.gatewayhub.payment.routing.web.dto.CreatePaymentRequest;
import ir.gatewayhub.payment.routing.web.dto.CreatePaymentResponse;
import ir.gatewayhub.payment.transaction.Currency;
import ir.gatewayhub.payment.transaction.services.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatePaymentResponse create(@RequestAttribute(GatewayAuthFilter.GATEWAY_ID) Long gatewayId,
                                        @RequestAttribute(GatewayAuthFilter.DEFAULT_CURRENCY) String defaultCurrency,
                                        @Valid @RequestBody CreatePaymentRequest request) {
        Currency currency = request.currency() != null
                ? request.currency()
                : Currency.valueOf(defaultCurrency);
        return CreatePaymentResponse.from(service.create(gatewayId, request.orderId(), request.amount(),
                currency, request.callbackUrl()));
    }


}
