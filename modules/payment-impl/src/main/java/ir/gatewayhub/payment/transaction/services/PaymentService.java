package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.TokenRequest;
import ir.gatewayhub.payment.api.spi.TokenResult;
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
    public PaymentService(PaymentTransactionRepository repository, Clock clock,
                          ProviderRegistry providers,
                          @Value("${payment.public-base-url}") String publicBaseUrl, PayTokenGenerator tokens,
                          PaymentStateService state) {
        this.repository = repository;
        this.clock = clock;
        this.providers = providers;
        this.publicBaseUrl = publicBaseUrl;
        this.tokens = tokens;
        this.state = state;
    }



    public CreatedPayment create(Long gatewayId, String orderId, BigDecimal amount,
                         Currency currency, String callbackUrl) {
        String token = tokens.generate();

        PaymentTransaction paymentTransaction = PaymentTransaction.create(gatewayId, orderId, amount, currency,
                tokens.hash(token), callbackUrl, clock.instant());

        try {
            repository.saveAndFlush(paymentTransaction);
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

        TokenResult result;
        try {
            result = provider.requestToken(new TokenRequest(
                    String.valueOf(started.transactionId()),
                    started.amountIrr(),
                    URI.create(publicBaseUrl + "/callback/" + payToken)
            ));
        } catch (RuntimeException exception) {
            state.fail(started.transactionId(), started.attemptId(), exception.getClass().getSimpleName());
            throw new ProviderUnavailableException(exception);
        }

        state.succeed(started.transactionId(),started.attemptId(),result);
        return result.redirectUrl();
    }
}
