package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.TokenRequest;
import ir.gatewayhub.payment.api.spi.TokenResult;
import ir.gatewayhub.payment.httplog.HttpLogRecorder;
import ir.gatewayhub.payment.httplog.ProviderCall;
import ir.gatewayhub.payment.routing.ProviderRegistry;
import ir.gatewayhub.payment.transaction.*;
import ir.gatewayhub.payment.transaction.Exceptions.DuplicateOrderException;
import ir.gatewayhub.payment.transaction.Exceptions.ProviderUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Clock;


@Service
public class PaymentService {

    private final PaymentTransactionRepository repository;
    private final Clock clock;
    private final String publicBaseUrl;
    private final ProviderRegistry providers;
    private final PayTokenGenerator tokens;
    private final PaymentStateService state;
    private final HttpLogRecorder httpLog;

    public PaymentService(PaymentTransactionRepository repository, Clock clock,
                          ProviderRegistry providers,
                          @Value("${payment.public-base-url}") String publicBaseUrl, PayTokenGenerator tokens,
                          PaymentStateService state, HttpLogRecorder httpLog) {
        this.repository = repository;
        this.clock = clock;
        this.providers = providers;
        this.publicBaseUrl = publicBaseUrl;
        this.tokens = tokens;
        this.state = state;
        this.httpLog = httpLog;
    }


    public CreatedPayment create(Long gatewayId, String orderId, BigDecimal amount,
                                 Currency currency, String callbackUrl) {
        String token = tokens.generate();

        PaymentTransaction paymentTransaction = PaymentTransaction.create(gatewayId, orderId, amount, currency,
                tokens.hash(token), callbackUrl, clock.instant());

        try {
            state.create(paymentTransaction);
        } catch (DataIntegrityViolationException e) {
            if (repository.findByGatewayIdAndMerchantOrderId(gatewayId, orderId).isPresent()) {
                throw new DuplicateOrderException(orderId);
            }
            throw e;
        }

        return new CreatedPayment(token, publicBaseUrl + "/pay/" + token, paymentTransaction.getStatus());
    }

    public URI startPayment(String payToken) {
        PaymentProvider provider = providers.first();
        var started = state.begin(tokens.hash(payToken), provider);

        URI callbackUrl = URI.create(publicBaseUrl + "/callback/" + payToken);

        TokenResult result;
        try {
            result = httpLog.record(new ProviderCall(
                            started.transactionId(), started.attemptId(),
                            provider.code().value(), "REQUEST_TOKEN"),
                    "amountIrr=" + started.amountIrr() + ", callbackUrl=" + callbackUrl,
                    () -> provider.requestToken(new TokenRequest(
                            String.valueOf(started.transactionId()), started.amountIrr(), callbackUrl)),
                    response -> "providerRef=" + response.providerRef()
                            + ", redirectUrl=" + response.redirectUrl());
        } catch (RuntimeException exception) {
            state.fail(started.transactionId(), started.attemptId(), exception.getClass().getSimpleName());
            throw new ProviderUnavailableException(exception);
        }

        state.succeed(started.transactionId(), started.attemptId(), result);
        return result.redirectUrl();
    }
}
