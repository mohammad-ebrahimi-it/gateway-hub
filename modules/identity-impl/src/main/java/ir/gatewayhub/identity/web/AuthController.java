package ir.gatewayhub.identity.web;

import ir.gatewayhub.identity.login.LoginService;
import ir.gatewayhub.identity.registration.RegisterOwner;
import ir.gatewayhub.identity.registration.RegistrationService;
import ir.gatewayhub.identity.token.AccessToken;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegistrationService registrationService;
    private final LoginService loginService;

    public AuthController(RegistrationService registrationService, LoginService loginService) {
        this.registrationService = registrationService;
        this.loginService = loginService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterOwner registerOwner(@Valid @RequestBody RegisterRequest request) {
        return registrationService.register(request.merchantName(), request.email(), request.password());
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AccessToken token = loginService.login(request.email(), request.password());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new LoginResponse(token.value(), "Bearer", token.expiresInSecond()));
    }
}
