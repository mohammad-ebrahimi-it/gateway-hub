package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.api.spi.TokenRequest;
import ir.gatewayhub.payment.api.spi.TokenResult;
import ir.gatewayhub.payment.routing.ProviderRegistry;
import ir.gatewayhub.payment.transaction.*;
import ir.gatewayhub.payment.transaction.Exceptions.DuplicateOrderException;
import ir.gatewayhub.payment.transaction.Exceptions.PaymentNotFoundException;
import ir.gatewayhub.payment.transaction.Exceptions.ProviderUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;


@Service
public class PaymentService {

    private final SecureRandom random = new SecureRandom();
    private final PaymentTransactionRepository repository;
    private final Clock clock;
    private final String publicBaseUrl;
    private final ProviderRegistry providers;
    private final PayTokenGenerator tokens;

    public PaymentService(PaymentTransactionRepository repository, Clock clock,
                          ProviderRegistry providers,
                          @Value("${payment.public-base-url}") String publicBaseUrl, PayTokenGenerator tokens) {
        this.repository = repository;
        this.clock = clock;
        this.providers = providers;
        this.publicBaseUrl = publicBaseUrl;
        this.tokens = tokens;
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
        var payment = repository.findByPayTokenHash(tokens.hash(payToken))
                .orElseThrow(PaymentNotFoundException::new);

        payment.startRouting(clock.instant());
        payment = repository.saveAndFlush(payment);

        TokenResult result;

        try {
            result = providers.first().requestToken(new TokenRequest(
                    String.valueOf(payment.getId()),
                    payment.getAmountIrr(),
                    URI.create(publicBaseUrl + "/callback/" + payToken)
            ));
        } catch (RuntimeException exception) {
            payment.markFailed();
            repository.saveAndFlush(payment);
            throw new ProviderUnavailableException(exception);
        }

        payment.makeRedirected();
        repository.saveAndFlush(payment);

        return result.redirectUrl();
    }
}
