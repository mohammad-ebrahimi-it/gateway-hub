package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.transaction.services.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PayController {
    private final PaymentService service;

    public PayController(PaymentService service) {
        this.service = service;
    }

    @GetMapping("/pay/{payToken}")

    public ResponseEntity<Void> pay(@PathVariable String payToken) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(service.startPayment(payToken))
                .build();
    }
}
