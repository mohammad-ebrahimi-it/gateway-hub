package ir.gatewayhub.paymentapp;

import ir.gatewayhub.payment.transaction.*;
import ir.gatewayhub.payment.transaction.services.CallbackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static ir.gatewayhub.payment.transaction.PaymentEventType.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentTimelineApiTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    PaymentTransactionRepository transactions;

    @Autowired
    PaymentEventRepository events;

    @Autowired
    PayTokenGenerator tokens;

    @Autowired
    CallbackService callbackService;

    PaymentTestSupport payment;

    @BeforeEach
    void setUp() {
        this.payment = new PaymentTestSupport(mvc, tokens, transactions);
    }

    @Test
    void full_flow_is_recorded_in_order() throws Exception {
        String token = payment.pendingVerifyPayment();
        assertThat(payment.verify(token)).hasStatus(200);

        assertThat(timeline(token)).extracting(PaymentEvent::getEventType).containsExactly(
                PAYMENT_CREATED, ROUTING_STARTED, REDIRECTED_TO_PROVIDER, CALLBACK_RECEIVED, VERIFY_CONFIRMED
        );
    }

    @Test
    void every_event_starts_where_the_previous_one_ended() throws Exception {
        String token = payment.pendingVerifyPayment();
        assertThat(payment.verify(token)).hasStatus(200);

        List<PaymentEvent> timeline = timeline(token);

        assertThat(timeline.getFirst().getFromStatus()).isNull();

        for (int i = 1; i < timeline.size(); i++) {
            assertThat(timeline.get(i).getFromStatus()).isEqualTo(timeline.get(i-1).getToStatus());
        }
        assertThat(timeline.getLast().getToStatus()).isEqualTo(payment.find(token).getStatus());
        assertThat(timeline.getLast().getToStatus()).isEqualTo(PaymentStatus.VERIFIED);
    }

    @Test
    void repeated_callback_and_verify_add_no_events() throws Exception {
        String token = payment.pendingVerifyPayment();
        assertThat(mvc.get().uri("/callback/{token}?status=OK", token).exchange()).hasStatus(303);
        assertThat(payment.verify(token)).hasStatus(200);
        assertThat(payment.verify(token)).hasStatus(200);

        assertThat(timeline(token)).extracting(PaymentEvent::getEventType).containsExactly(
                PAYMENT_CREATED, ROUTING_STARTED, REDIRECTED_TO_PROVIDER, CALLBACK_RECEIVED, VERIFY_CONFIRMED
        );
    }

    @Test
    void concurrent_callbacks_leave_exactly_one_callback_event() throws Exception {
        String token = payment.redirectedPayment();

        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return callbackService.handleCallback(token, "OK");
                }));
            }
            start.countDown();
            for (Future<?> future: futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(timeline(token)).extracting(PaymentEvent::getEventType)
                .filteredOn(type -> type == CALLBACK_RECEIVED)
                .hasSize(1);
    }

    private List<PaymentEvent> timeline(String token) {
        return events.findByTransactionIdOrderByIdAsc(payment.find(token).getId());
    }
}
