package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.transaction.services.CallbackService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class CallbackController {

    private final CallbackService service;

    public CallbackController(CallbackService service) {
        this.service = service;
    }

    @RequestMapping(path = "callback/{payToken}", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<Void> callback(@PathVariable String payToken,
                                         @RequestParam(name = "status", required = false) String status) {
        return ResponseEntity.status(HttpStatus.SEE_OTHER)
                .location(service.handleCallback(payToken, status))
                .build();
    }
}
