package ir.gatewayhub.identity.web;

import org.springframework.http.ResponseCookie;

import java.time.Duration;

public final class RefreshCookies {
    static final String NAME = "refresh_token";

    static ResponseCookie crate(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
    }

    static ResponseCookie clear() {
        return crate("", Duration.ZERO);
    }
}
