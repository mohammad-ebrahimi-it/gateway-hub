package ir.gatewayhub.payment.transaction.services;

import ir.gatewayhub.payment.api.spi.PaymentProvider;
import ir.gatewayhub.payment.api.spi.ProviderCode;
import ir.gatewayhub.payment.api.spi.VerifyRequest;
import ir.gatewayhub.payment.api.spi.VerifyResult;
import ir.gatewayhub.payment.routing.Exceptions.UnknownProviderException;
import ir.gatewayhub.payment.routing.ProviderRegistry;
import ir.gatewayhub.payment.transaction.Exceptions.VerifyInconclusiveException;
import ir.gatewayhub.payment.transaction.PayTokenGenerator;
import ir.gatewayhub.payment.transaction.PaymentStatus;
import ir.gatewayhub.payment.transaction.VerificationResult;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
public class VerifyService {

    private final PaymentStateService state;
    private final PayTokenGenerator tokens;
    private final ProviderRegistry providers;

    public VerifyService(PaymentStateService state, PayTokenGenerator tokens, ProviderRegistry providers) {
        this.state = state;
        this.tokens = tokens;
        this.providers = providers;
    }

    public VerificationResult verify(String payToken, Long gatewayId) {
        PaymentStateService.VerifyContext context = state.prepareVerify(tokens.hash(payToken), gatewayId);

        if (context.status() != PaymentStatus.PENDING_VERIFY) {
            return response(context, context.status(), true);
        }

        VerifyResult result = askProvider(context);

        PaymentStateService.VerifyOutcome outcome = completeWithRetry(context.transactionId(), result.outcome() == VerifyResult.Outcome.CONFIRMED);

        return response(context, outcome.status(), !outcome.changed());
    }

    private VerifyResult askProvider(PaymentStateService.VerifyContext context) {
        PaymentProvider provider = findProvider(context.providerCode());

        if (provider == null) {
            throw new IllegalStateException("no provider registered for code " + context.providerCode());
        }

        try {
            return provider.verify(new VerifyRequest(
                    String.valueOf(context.transactionId()), context.providerRef(), context.amountIrr()
            ));
        } catch (RuntimeException exception) {
            state.recordVerifyInconclusive(context.transactionId(), context.status(),
                    exception.getClass().getSimpleName());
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

    private static VerificationResult response(PaymentStateService.VerifyContext context, PaymentStatus status,
                                               boolean alreadyProcessed) {
        return new VerificationResult(context.merchantOrderId(), status, context.amount(),
                context.currency(), context.providerRef(), alreadyProcessed);
    }

    private PaymentProvider findProvider(String code) {
        try {
            return providers.get(new ProviderCode(code));
        } catch (UnknownProviderException exception) {
            throw new IllegalStateException("payment was routed to a provider that is not registered: " + code, exception);
        }
    }


}
