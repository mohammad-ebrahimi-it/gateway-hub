package ir.gatewayhub.paymentapp;

import ir.gatewayhub.adapter.mock.MockPaymentProvider;
import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.routing.web.dto.VerifyPaymentResponse;
import ir.gatewayhub.payment.transaction.*;
import ir.gatewayhub.payment.transaction.services.VerifyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class VerifyApiTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    PaymentTransactionRepository transactions;

    @Autowired
    PaymentAttemptRepository attempts;

    @Autowired
    PayTokenGenerator tokens;

    @Autowired
    VerifyService verifyService;

    @Autowired
    List<PaymentProvider> providers;

    @Autowired
    PaymentEventRepository events;

    PaymentTestSupport payment;

    @BeforeEach
    void setUp() {
        this.payment = new PaymentTestSupport(mvc, tokens, transactions);
    }


    @Test
    void confirmed_payment_becomes_verified() throws Exception {
        String token = payment.pendingVerifyPayment();

        MvcTestResult result = verify(token, "1");

        assertThat(result).hasStatus(200);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("VERIFIED");
        assertThat(result).bodyJson().extractingPath("$.alreadyProcessed").isEqualTo(false);
        assertThat(payment.find(token).getStatus()).isEqualTo(PaymentStatus.VERIFIED);
    }

    @Test
    void repeated_verify_returns_the_same_result_without_calling_provider() throws Exception {
        String token = payment.pendingVerifyPayment();
        assertThat(verify(token, "1")).hasStatus(200);

        script(token, MockPaymentProvider.VerifyBehavior.TIMEOUT);
        MvcTestResult second = verify(token, "1");

        assertThat(second).hasStatus(200);
        assertThat(second).bodyJson().extractingPath("$.status").isEqualTo("VERIFIED");
        assertThat(second).bodyJson().extractingPath("$.alreadyProcessed").isEqualTo(true);
    }

    @Test
    void rejected_payment_becomes_failed() throws Exception {
        String token = payment.pendingVerifyPayment();
        script(token, MockPaymentProvider.VerifyBehavior.REJECT);

        MvcTestResult result = verify(token, "1");

        assertThat(result).hasStatus(200);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("FAILED");
        assertThat(payment.find(token).getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void provider_timeout_keeps_pending_and_retry_succeeds() throws Exception {
        String token = payment.pendingVerifyPayment();
        script(token, MockPaymentProvider.VerifyBehavior.TIMEOUT);

        MvcTestResult first = verify(token, "1");

        assertThat(first).hasStatus(503);
        assertThat(first).bodyJson().extractingPath("$.code").isEqualTo("VERIFY_INCONCLUSIVE");
        assertThat(payment.find(token).getStatus()).isEqualTo(PaymentStatus.PENDING_VERIFY);

        script(token, MockPaymentProvider.VerifyBehavior.CONFIRM);
        MvcTestResult retry = verify(token, "1");

        assertThat(retry).hasStatus(200);
        assertThat(retry).bodyJson().extractingPath("$.status").isEqualTo("VERIFIED");

        assertThat(events.findByTransactionIdOrderByIdAsc(payment.find(token).getId()))
                .extracting(PaymentEvent::getEventType)
                .containsSubsequence(PaymentEventType.VERIFY_INCONCLUSIVE, PaymentEventType.VERIFY_CONFIRMED);
    }

    @Test
    void verify_before_callback_is_rejected() throws Exception {
        String token = payment.redirectedPayment();

        MvcTestResult result = verify(token, "1");

        assertThat(result).hasStatus(409);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_PAYMENT_STATE");
        assertThat(payment.find(token).getStatus()).isEqualTo(PaymentStatus.REDIRECTED);
    }

    @Test
    void another_gateway_cannot_verify_my_payment() throws Exception {
        String token = payment.pendingVerifyPayment();

        MvcTestResult result = verify(token, "2");

        assertThat(result).hasStatus(404);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("PAYMENT_NOT_FOUND");
        assertThat(payment.find(token).getStatus()).isEqualTo(PaymentStatus.PENDING_VERIFY);
    }

    @Test
    void unknown_token_is_not_found() {
        MvcTestResult result = verify("no-souch-token", "1");

        assertThat(result).hasStatus(404);
    }

    @Test
    void concurrent_verifies_settle_the_payment_exactly_once() throws Exception {
        String token = payment.pendingVerifyPayment();
        int threads = 4;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<VerifyPaymentResponse> responses = new ArrayList<>();

        try {
            List<Future<VerificationResult>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return verifyService.verify(token, 1L);
                }));
            }
            start.countDown();
            for (Future<VerificationResult> future : futures) {
                responses.add(VerifyPaymentResponse.from(future.get(10, TimeUnit.SECONDS)));
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(responses).allMatch(response -> response.status() == PaymentStatus.VERIFIED);
        assertThat(responses).filteredOn(response -> !response.alreadyProcessed()).hasSize(1);
        assertThat(payment.find(token).getStatus()).isEqualTo(PaymentStatus.VERIFIED);
    }

    @Test
    void repeated_verify_after_rejection_returns_failed_without_calling_provider() throws Exception {
        String token = payment.pendingVerifyPayment();
        script(token, MockPaymentProvider.VerifyBehavior.REJECT);

        MvcTestResult first = verify(token, "1");
        assertThat(first).hasStatus(200);
        assertThat(first).bodyJson().extractingPath("$.status").isEqualTo("FAILED");
        assertThat(first).bodyJson().extractingPath("$.alreadyProcessed").isEqualTo(false);

        script(token, MockPaymentProvider.VerifyBehavior.CONFIRM);
        MvcTestResult second = verify(token, "1");

        assertThat(second).hasStatus(200);
        assertThat(second).bodyJson().extractingPath("$.status").isEqualTo("FAILED");
        assertThat(second).bodyJson().extractingPath("$.alreadyProcessed").isEqualTo(true);
    }

    private MvcTestResult verify(String token, String gatewayId) {
        return mvc.post()
                .uri("/api/v1/payments/{token}/verify", token)
                .header("Authorization", "Bearer gh_test_1")
                .exchange();
    }

    private void script(String token, MockPaymentProvider.VerifyBehavior behavior) {
        PaymentAttempt attempt = attempts.findByTransactionIdOrderBySeq(payment.find(token).getId()).getFirst();
        MockPaymentProvider mock = providers.stream()
                .filter(provider -> provider.code().value().equals(attempt.getProviderCode()))
                .filter(MockPaymentProvider.class::isInstance)
                .map(MockPaymentProvider.class::cast)
                .findFirst()
                .orElseThrow();
        mock.scriptVerify(attempt.getProviderRef(), behavior);
    }
}
