package ir.gatewayhub.paymentapp;

import com.jayway.jsonpath.JsonPath;
import ir.gatewayhub.payment.transaction.PayTokenGenerator;
import ir.gatewayhub.payment.transaction.PaymentStatus;
import ir.gatewayhub.payment.transaction.PaymentTransaction;
import ir.gatewayhub.payment.transaction.PaymentTransactionRepository;
import ir.gatewayhub.payment.transaction.services.CallbackService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CallbackApiTest {

    private static final Instant T = Instant.parse("2026-12-18T10:00:00Z");

    @Autowired MockMvcTester mvc;
    @Autowired PaymentTransactionRepository transactions;
    @Autowired PayTokenGenerator tokens;
    @Autowired CallbackService callbackService;

    @Test
    void first_callback_moves_to_pending_verify_and_redirects_to_merchant() throws Exception {
        String orderId = UUID.randomUUID().toString();
        String token = redirectedPayment(orderId);

        MvcTestResult result = mvc.get().uri("/callback/{token}?status={s}", token, "OK").exchange();

        assertThat(result).hasStatus(303);
        assertThat(result.getResponse().getHeader("Location"))
                .startsWith("https://shop.test/callback?")
                .contains("payToken=" + token)
                .contains("orderId=" + orderId);

        PaymentTransaction tx = find(token);
        assertThat(tx.getStatus()).isEqualTo(PaymentStatus.PENDING_VERIFY);
        assertThat(tx.getProviderReportedStatus()).isEqualTo("OK");
        assertThat(tx.getCallbackReceivedAt()).isNotNull();
    }

    @Test
    void repeated_callback_redirects_again_without_changing_anything() throws Exception {
        String token = redirectedPayment(UUID.randomUUID().toString());

        MvcTestResult first = mvc.get().uri("/callback/{token}?status=OK", token).exchange();
        MvcTestResult second = mvc.get().uri("/callback/{token}?status=NOK", token).exchange();

        assertThat(second).hasStatus(303);
        assertThat(second.getResponse().getHeader("Location"))
                .isEqualTo(first.getResponse().getHeader("Location"));
        assertThat(find(token).getProviderReportedStatus()).isEqualTo("OK");
    }

    @Test
    void order_id_cannot_inject_extra_query_parameters() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String token = redirectedPayment("A&B 1" + suffix);

        MvcTestResult result = mvc.get().uri("/callback/{token}", token).exchange();

        assertThat(result.getResponse().getHeader("Location")).contains("orderId=A%26B%201" + suffix);
    }

    @Test
    void unknown_token_is_not_found() {
        MvcTestResult result = mvc.get().uri("/callback/{token}", "no-such-token").exchange();

        assertThat(result).hasStatus(404);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("PAYMENT_NOT_FOUND");
    }

    @Test
    void callback_before_user_was_redirected_is_rejected() throws Exception {
        String token = createPayment(UUID.randomUUID().toString());

        MvcTestResult result = mvc.get().uri("/callback/{token}", token).exchange();

        assertThat(result).hasStatus(409);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_PAYMENT_STATE");
        assertThat(find(token).getStatus()).isEqualTo(PaymentStatus.CREATED);
    }

    @Test
    void stale_copy_cannot_overwrite_newer_state() throws Exception {
        String token = redirectedPayment(UUID.randomUUID().toString());
        PaymentTransaction copyA = find(token);
        PaymentTransaction copyB = find(token);

        copyA.receiveCallback("OK", T);
        transactions.saveAndFlush(copyA);

        copyB.receiveCallback("NOK", T);
        assertThatThrownBy(() -> transactions.saveAndFlush(copyB))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void concurrent_callbacks_end_in_one_state_without_errors() throws Exception {
        String token = redirectedPayment(UUID.randomUUID().toString());
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        Set<URI> locations = new HashSet<>();
        try {
            List<Future<URI>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return callbackService.handleCallback(token, "OK");
                }));
            }
            start.countDown();
            for (Future<URI> future : futures) {
                locations.add(future.get(10, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(locations).hasSize(1);
        assertThat(find(token).getStatus()).isEqualTo(PaymentStatus.PENDING_VERIFY);
    }

    private String createPayment(String orderId) throws Exception {
        MvcTestResult created = mvc.post()
                .uri("/api/v1/payments")
                .header("X-Gateway-Id", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"orderId":"%s","amount":50000,"currency":"IRT",
                         "callbackUrl":"https://shop.test/callback"}
                        """.formatted(orderId))
                .exchange();
        assertThat(created).hasStatus(201);
        return JsonPath.read(created.getResponse().getContentAsString(), "$.payToken");
    }

    private String redirectedPayment(String orderId) throws Exception {
        String token = createPayment(orderId);
        assertThat(mvc.get().uri("/pay/{token}", token).exchange()).hasStatus(302);
        return token;
    }

    private PaymentTransaction find(String token) {
        return transactions.findByPayTokenHash(tokens.hash(token)).orElseThrow();
    }
}