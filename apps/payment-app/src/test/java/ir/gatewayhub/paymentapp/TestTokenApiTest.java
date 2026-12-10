package ir.gatewayhub.paymentapp;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class TestTokenApiTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void returns_redirect_url() {
        MvcTestResult result = post("""
                 {"provider":"mock-a","orderId":"1001","amountIrr":500000,
                                  "callbackUrl":"https://shop.test/callback"}
                """);
        assertThat(result).hasStatus(200);
        assertThat(result).bodyJson().extractingPath("$.redirectUrl")
                .asString().startsWith("https://mock.test/pay/");
    }

    @Test
    void reject_unknown_provider() {
        var result = post("""
                {"provider":"saman","orderId":"1001","amountIrr":500000,
                 "callbackUrl":"https://shop.test/callback"}
                """);

        assertThat(result).hasStatus(422);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNKNOWN_PROVIDER");
    }

    @Test
    void rejects_negative_amount() {
        var result = post("""
                {"provider":"mock-a","orderId":"1001","amountIrr":-5,
                 "callbackUrl":"https://shop.test/callback"}
                """);

        assertThat(result).hasStatus(422);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
    }

    private MvcTestResult post(String json) {
        return mvc.post()
                .uri("/api/v1/test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }
}
