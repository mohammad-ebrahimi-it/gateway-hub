package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.VerifyRequest;
import ir.gatewayhub.payment.api.spi.VerifyResult;
import ir.gatewayhub.payment.routing.web.dto.VerifyPaymentResponse;
import ir.gatewayhub.payment.transaction.Exceptions.VerifyInconclusiveException;
import ir.gatewayhub.payment.transaction.PayTokenGenerator;
import ir.gatewayhub.payment.transaction.PaymentStateService;
import ir.gatewayhub.payment.transaction.PaymentStatus;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class VerifyService {

    private final PaymentStateService state;
    private final PayTokenGenerator tokens;
    private final Map<String, PaymentProvider> providersByCode;

    public VerifyService(PaymentStateService state, PayTokenGenerator tokens, List<PaymentProvider> providers) {
        this.state = state;
        this.tokens = tokens;
        this.providersByCode = providers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        provider -> provider.code().value(), Function.identity(), (first, second) -> first
                ));
    }

    public VerifyPaymentResponse verify(String payToken, Long gatewayId) {
        PaymentStateService.VerifyContext context = state.prepareVerify(tokens.hash(payToken), gatewayId);

        if (context.status() != PaymentStatus.PENDING_VERIFY) {
            return response(context, context.status(), true);
        }

        VerifyResult result = askProvider(context);

        PaymentStateService.VerifyOutcome outcome = completeWithRetry(context.transactionId(), result.outcome() == VerifyResult.Outcome.CONFIRMED);

        return response(context, outcome.status(), !outcome.changed());
    }

    private VerifyResult askProvider(PaymentStateService.VerifyContext context) {
        PaymentProvider provider = providersByCode.get(context.providerCode());

        if (provider == null) {
            throw new IllegalStateException("no provider registered for code " + context.providerCode());
        }

        try {
            return provider.verify(new VerifyRequest(
                    String.valueOf(context.transactionId()), context.providerRef(), context.amountIrr()
            ));
        } catch (RuntimeException exception) {
            throw new VerifyInconclusiveException(exception);
        }
    }

    private PaymentStateService.VerifyOutcome completeWithRetry(Long transactionId, boolean confirmed) {
        try {
            return state.completeVerify(transactionId, confirmed);
        } catch (OptimisticLockingFailureException exception) {
            return state.completeVerify(transactionId, confirmed);
        }
    }

    private static VerifyPaymentResponse response(PaymentStateService.VerifyContext context, PaymentStatus status,
                                                  boolean alreadyProcessed) {
        return new VerifyPaymentResponse(context.merchantId(), status, context.amount(),
                context.currency(), context.providerRef(), alreadyProcessed);
    }


}
