package ir.gatewayhub.paymentapp;

import com.jayway.jsonpath.JsonPath;
import ir.gatewayhub.payment.transaction.PayTokenGenerator;
import ir.gatewayhub.payment.transaction.PaymentTransaction;
import ir.gatewayhub.payment.transaction.PaymentTransactionRepository;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class PaymentTestSupport {
    MockMvcTester mvc;

    PayTokenGenerator tokens;

    PaymentTransactionRepository transactions;

    public PaymentTestSupport(MockMvcTester mvc, PayTokenGenerator tokens, PaymentTransactionRepository transactions) {

        this.mvc = mvc;
        this.tokens = tokens;
        this.transactions = transactions;
    }


     String createPayment(String orderId) throws Exception {
        MvcTestResult created = mvc.post()
                .uri("/api/v1/payments")
                .header("Authorization", "Bearer gh_test_1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"orderId":"%s","amount":50000,"currency":"IRT",
                                                 "callbackUrl":"https://shop.test/callback"}
                        """.formatted(orderId))
                .exchange();

        assertThat(created).hasStatus(201);

        return JsonPath.read(created.getResponse().getContentAsString(), "$.payToken");
    }

    String createPayment() throws Exception {
        return createPayment(UUID.randomUUID().toString());
    }

     String redirectedPayment(String orderId) throws Exception {
        String token = createPayment(orderId);

        assertThat(mvc.get().uri("/pay/{token}", token).exchange()).hasStatus(302);

        return token;
    }

    String redirectedPayment() throws Exception {
        return redirectedPayment(UUID.randomUUID().toString());
    }

     String pendingVerifyPayment() throws Exception {
        String token = redirectedPayment();

        assertThat(mvc.get().uri("/callback/{token}?status=OK", token).exchange()).hasStatus(303);

        return token;
    }

    MvcTestResult verify(String token) {
        return mvc.post()
                .uri("/api/v1/payments/{token}/verify", token)
                .header("Authorization", "Bearer gh_test_1")
                .exchange();
    }

    PaymentTransaction find(String token) {
        return transactions.findByPayTokenHash(tokens.hash(token)).orElseThrow();
    }


}
