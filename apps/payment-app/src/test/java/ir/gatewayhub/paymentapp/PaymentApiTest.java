package ir.gatewayhub.paymentapp;

import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentApiTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void creates_payment_once_for_each_order() {
        String body = """
                {"orderId":"%s","amount":50000,"currency":"IRT",
                 "callbackUrl":"https://shop.test/callback"}
                """.formatted(UUID.randomUUID());

        assertThat(post(body)).hasStatus(201);
        assertThat(post(body)).hasStatus(409);
    }
    private MvcTestResult post(String body) {
        return mvc.post()
                .uri("/api/v1/payments")
                .header("X-Gateway-Id", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }
}
