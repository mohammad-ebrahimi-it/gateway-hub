package ir.gatewayhub.identity.web;

import ir.gatewayhub.identity.registration.RegisterOwner;
import ir.gatewayhub.identity.registration.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegistrationService registrationService;

    public AuthController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterOwner registerOwner(@Valid @RequestBody RegisterRequest request) {
        return registrationService.register(request.merchantName(), request.email(), request.password());
    }
}
