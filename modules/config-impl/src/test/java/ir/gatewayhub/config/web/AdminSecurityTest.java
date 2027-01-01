package ir.gatewayhub.config.web;

import ir.gatewayhub.config.gateway.GatewayService;
import ir.gatewayhub.config.token.TokenService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

@WebMvcTest(properties =
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:1/jwks.json")
public class AdminSecurityTest {
    private static final String BODY = """
            {"name": "shop", "domain": "shop.ir", "defaultCurrency": "IRR"}
            """;
    @SpringBootConfiguration
    @Import({AdminGatewayController.class, ConfigExceptionHandler.class,
    AdminSecurityConfiguration.class})
    static class TestApp {}
    
    @Autowired
    MockMvcTester mvc;
    
    @MockitoBean
    GatewayService gatewayService;
    
    @MockitoBean
    TokenService tokenService;

    @Test
    void request_without_token_is_rejected() {
        assertThat(mvc.post().uri("/admin/v1/gateways")
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .containsHeader(HttpHeaders.WWW_AUTHENTICATE);

        verifyNoInteractions(gatewayService);
    }

    @Test
    void malformed_token_is_rejected() {
        assertThat(mvc.post().uri("/admin/v1/gateways")
                .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
                .hasStatus(HttpStatus.UNAUTHORIZED);

        verifyNoInteractions(gatewayService);
    }

    @Test
    void authenticated_user_can_create_gateway() {
        assertThat(mvc.post().uri("/admin/v1/gateways")
                .with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
                .hasStatus(HttpStatus.CREATED);
    }
}
