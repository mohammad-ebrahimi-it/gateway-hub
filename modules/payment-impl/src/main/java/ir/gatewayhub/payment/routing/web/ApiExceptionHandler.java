package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.routing.Exceptions.UnknownProviderException;
import ir.gatewayhub.payment.transaction.Exceptions.*;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice(basePackages = "ir.gatewayhub.payment")
public class ApiExceptionHandler {
    @ExceptionHandler(UnknownProviderException.class)
    ProblemDetail handleUnknownProvider(UnknownProviderException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage()
        );

        problemDetail.setProperty("code", "UNKNOWN_PROVIDER");

        return problemDetail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, "invalid request"
        );

        Map<String, List<@Nullable String>> errors = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.groupingBy(
                        FieldError::getField,
                        Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())
                ));

        problem.setProperty("code", "VALIDATION_FAILED");
        problem.setProperty("errors", errors);

        return problem;
    }

    @ExceptionHandler(DuplicateOrderException.class)
    ProblemDetail handleDuplicateOrder(DuplicateOrderException ex) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setProperty("code", "DUPLICATE_ORDER");
        return problem;
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    ProblemDetail handleNotFound(PaymentNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler({InvalidPaymentStateException.class, OptimisticLockingFailureException.class})
    ProblemDetail handleInvalidStatus(RuntimeException exception) {
        return problem(HttpStatus.CONFLICT, "INVALID_PAYMENT_STATE", exception.getMessage());
    }

    @ExceptionHandler(ProviderUnavailableException.class)
    ProblemDetail handleProviderDown(ProviderUnavailableException exception) {
        return problem(HttpStatus.BAD_GATEWAY, "PROVIDER_UNAVAILABLE", exception.getMessage());
    }

    @ExceptionHandler(VerifyInconclusiveException.class)
    ProblemDetail handleVerifyInconclusive(VerifyInconclusiveException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "VERIFY_INCONCLUSIVE", exception.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);

        return problem;
    }
}
