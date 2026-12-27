package ir.gatewayhub.paymentapp;

import com.jayway.jsonpath.JsonPath;
import ir.gatewayhub.payment.transaction.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentApiTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    PaymentTransactionRepository transactions;

    @Autowired
    PaymentAttemptRepository attempts;

    @Autowired
    PayTokenGenerator tokens;

    @Test
    void creates_payment_once_for_each_order() {
        String body = """
                {"orderId":"%s","amount":50000,"currency":"IRT",
                 "callbackUrl":"https://shop.test/callback"}
                """.formatted(UUID.randomUUID());

        assertThat(post(body)).hasStatus(201);
        assertThat(post(body)).hasStatus(409);
    }

    @Test
    void redirects_payer_only_one() throws Exception {
        MvcTestResult response = post("""
                {"orderId":"%s","amount":50000,"currency":"IRT",
                 "callbackUrl":"https://shop.test/callback"}
                """.formatted(UUID.randomUUID()));
        String payToken = JsonPath.read(response.getResponse().getContentAsString(), "$.payToken");

        var tx = transactions.findByPayTokenHash(tokens.hash(payToken)).orElseThrow();
        MvcTestResult first = mvc.get().uri("/pay/{token}", payToken).exchange();
        List<PaymentAttempt> saved = attempts.findByTransactionIdOrderBySeq(tx.getId());

        assertThat(first).hasStatus(302);
        assertThat(first.getResponse().getHeader("Location")).startsWith("https://mock.test/pay/");

        assertThat(mvc.get().uri("/pay/{token}", payToken).exchange()).hasStatus(409);

        assertThat(saved).hasSize(1);
        assertThat(saved.getFirst().getStatus()).isEqualTo(AttemptStatus.SUCCEEDED);
        assertThat(first.getResponse().getHeader("Location")).endsWith(saved.getFirst().getProviderRef());
    }

    @Test
    void rejects_negative_amount() {
        assertThat(post("""
                {"orderId":"x-1","amount":-5,"currency":"IRT",
                 "callbackUrl":"https://shop.test/callback"}
                """)).hasStatus(422);
    }

    private MvcTestResult post(String body) {
        return mvc.post()
                .uri("/api/v1/payments")
                .header("Authorization", "Bearer gh_test_1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }
}
