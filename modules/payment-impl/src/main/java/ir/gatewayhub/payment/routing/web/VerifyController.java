package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.gatewayauth.GatewayAuthFilter;
import ir.gatewayhub.payment.routing.web.dto.VerifyPaymentResponse;
import ir.gatewayhub.payment.transaction.services.VerifyService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class VerifyController {
    private final VerifyService service;

    public VerifyController(VerifyService service) {
        this.service = service;
    }

    @PostMapping("/{payToken}/verify")
    public VerifyPaymentResponse verify(@PathVariable String payToken,
                                        @RequestAttribute(GatewayAuthFilter.GATEWAY_ID) Long gatewayId) {
        return VerifyPaymentResponse.from(service.verify(payToken, gatewayId));
    }
}
