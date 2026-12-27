package ir.gatewayhub.paymentapp;

import com.jayway.jsonpath.JsonPath;
import ir.gatewayhub.payment.transaction.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.io.UnsupportedEncodingException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(BrokenProviderConfig.class)
public class FailedProviderApiTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    PaymentTransactionRepository transactions;

    @Autowired
    PaymentAttemptRepository attempts;

    @Autowired
    PayTokenGenerator tokens;

    @Autowired
    PaymentEventRepository events;

    @Test
    void should_expected_error() throws UnsupportedEncodingException {

        MvcTestResult response = post("""
                {"orderId":"%s","amount":50000,"currency":"IRT",
                 "callbackUrl":"https://shop.test/callback"}
                """.formatted(UUID.randomUUID())
        );

        String token = JsonPath.read(response.getResponse().getContentAsString(), "$.payToken");

        PaymentTransaction transaction = transactions.findByPayTokenHash(tokens.hash(token)).orElseThrow();
        var first = mvc.get().uri("/pay/{token}", token).exchange();
        var paymentAttempts = attempts.findByTransactionIdOrderBySeq(transaction.getId());

        assertThat(first).hasStatus(502);
        assertThat(first).bodyJson().extractingPath("$.code").isEqualTo("PROVIDER_UNAVAILABLE");
        assertThat(paymentAttempts.getFirst().getProviderRef()).isNull();
        assertThat(paymentAttempts).hasSize(1);
        assertThat(paymentAttempts.getFirst().getStatus()).isEqualByComparingTo(AttemptStatus.FAILED);

        var failedTransaction = transactions.findByPayTokenHash(tokens.hash(token)).orElseThrow();
        assertThat(failedTransaction.getStatus()).isEqualTo(PaymentStatus.FAILED);

        var timeline = events.findByTransactionIdOrderByIdAsc(transaction.getId());

        assertThat(timeline).extracting(PaymentEvent::getEventType)
                .containsExactly(PaymentEventType.PAYMENT_CREATED, PaymentEventType.ROUTING_STARTED,
                        PaymentEventType.ROUTING_FAILED);
        assertThat(timeline.getLast().getDetail()).isEqualTo("IllegalStateException");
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
