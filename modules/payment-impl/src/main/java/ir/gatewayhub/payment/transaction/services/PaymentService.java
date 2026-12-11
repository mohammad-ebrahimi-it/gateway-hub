package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.api.spi.TokenRequest;
import ir.gatewayhub.payment.api.spi.TokenResult;
import ir.gatewayhub.payment.routing.ProviderRegistry;
import ir.gatewayhub.payment.transaction.*;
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
import java.util.Optional;


@Service
public class PaymentService {

    private final SecureRandom random = new SecureRandom();
    private final PaymentTransactionRepository repository;
    private final Clock clock;
    private final String publicBaseUrl;
    private final ProviderRegistry providers;

    public PaymentService(PaymentTransactionRepository repository, Clock clock,
                          ProviderRegistry providers,
                          @Value("${payment.public-base-url}") String publicBaseUrl) {
        this.repository = repository;
        this.clock = clock;
        this.providers = providers;
        this.publicBaseUrl = publicBaseUrl;
    }

    public record Create(String payToken, String payUrl, PaymentStatus status) {
    }

    public Create create(Long gatewayId, String orderId, BigDecimal amount,
                         Currency currency, String callbackUrl) {
        String token = newToken();

        PaymentTransaction paymentTransaction = PaymentTransaction.create(gatewayId, orderId, amount, currency,
                sha256(token), callbackUrl, clock.instant());

        try {
            repository.saveAndFlush(paymentTransaction);
        } catch (DataIntegrityViolationException e) {
            if (repository.findByGatewayIdAndMerchantOrderId(gatewayId, orderId).isPresent()) {
                throw new DuplicateOrderException(orderId);
            }
            throw e;
        }

        return new Create(token, publicBaseUrl + "/pay/" + token, paymentTransaction.getStatus());
    }

    public URI startPayment(String payToken) {
        var payment = repository.findByPayTokenHash(sha256(payToken))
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

    private String newToken() {
        byte[] bytes = new byte[32];

        random.nextBytes(bytes);

        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
