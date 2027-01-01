package ir.gatewayhub.identity.web;

import ir.gatewayhub.identity.login.LoginService;
import ir.gatewayhub.identity.registration.RegisterOwner;
import ir.gatewayhub.identity.registration.RegistrationService;
import ir.gatewayhub.identity.session.InvalidRefreshTokenException;
import ir.gatewayhub.identity.session.SessionService;
import ir.gatewayhub.identity.session.TokenPair;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegistrationService registrationService;
    private final LoginService loginService;
    private final SessionService sessionService;
    private final Clock clock;

    public AuthController(RegistrationService registrationService, LoginService loginService, SessionService sessionService, Clock clock) {
        this.registrationService = registrationService;
        this.loginService = loginService;
        this.sessionService = sessionService;
        this.clock = clock;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterOwner registerOwner(@Valid @RequestBody RegisterRequest request) {
        return registrationService.register(request.merchantName(), request.email(), request.password());
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenPair pair = loginService.login(request.email(), request.password());

        return tokenResponse(pair);
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new InvalidRefreshTokenException();
        }

        return tokenResponse(sessionService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken) {
        if (refreshToken != null) {
            sessionService.logout(refreshToken);
        }

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, RefreshCookies.clear().toString())
                .build();
    }

    private ResponseEntity<LoginResponse> tokenResponse(TokenPair pair) {
        Duration remaining = Duration.between(clock.instant(), pair.refreshTokenExpiresAt());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE,
                        RefreshCookies.crate(pair.refreshToken(), remaining).toString())
                .body(new LoginResponse(pair.accessToken().value(), "Bearer", pair.accessToken().expiresInSecond()));
    }

}
