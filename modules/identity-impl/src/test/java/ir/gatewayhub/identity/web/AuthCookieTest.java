package ir.gatewayhub.identity.web;

import ir.gatewayhub.identity.login.LoginService;
import ir.gatewayhub.identity.registration.RegistrationService;
import ir.gatewayhub.identity.session.SessionService;
import ir.gatewayhub.identity.session.TokenPair;
import ir.gatewayhub.identity.token.AccessToken;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;


import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AuthCookieTest {
    private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");

    @Mock
    RegistrationService registration;

    @Mock
    LoginService login;
    @Mock
    SessionService sessions;

    private MockMvcTester mvc;

    @BeforeEach
    void setUp() {
        AuthController authController = new AuthController(registration, login, sessions, Clock.fixed(NOW, ZoneOffset.UTC));
        
        mvc = MockMvcTester.of(List.of(authController), 
                builder -> builder.setControllerAdvice(new IdentityExceptionHandler()).build());
    }

    @Test
    void refresh_sets_a_protected_cookie() {
        when(sessions.refresh("old")).thenReturn(
                new TokenPair(new AccessToken("jwt", 600), "new", NOW.plusSeconds(3600)));

        assertThat(mvc.post().uri("/api/v1/auth/refresh")
                .cookie(new Cookie("refresh_token", "old")))
                .hasStatusOk()
                .cookies().hasCookieSatisfying("refresh_token", cookie -> {
                   assertThat(cookie.getValue()).isEqualTo("new");
                   assertThat(cookie.isHttpOnly()).isTrue();
                   assertThat(cookie.getSecure()).isTrue();
                   assertThat(cookie.getAttribute("SameSite")).isEqualTo("Strict");
                   assertThat(cookie.getMaxAge()).isEqualTo(3600);
                });
    }

    @Test
    void refresh_without_cookie_is_unauthorized() {
        assertThat(mvc.post().uri("/api/v1/auth/refresh"))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void logout_revokes_the_session_and_clears_the_cookie() {
        assertThat(mvc.post().uri("/api/v1/auth/logout")
                .cookie(new Cookie("refresh_token", "raw")))
                .hasStatus(HttpStatus.NO_CONTENT)
                .cookies().hasCookieSatisfying("refresh_token",
                        cookie -> assertThat(cookie.getMaxAge()).isZero());


        verify(sessions).logout("raw");
    }
}
