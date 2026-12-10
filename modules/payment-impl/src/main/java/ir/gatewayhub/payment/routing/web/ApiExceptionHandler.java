package ir.gatewayhub.payment.routing.web;

import ir.gatewayhub.payment.routing.Exceptions.UnknownProviderException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(UnknownProviderException.class)
    ProblemDetail handleUnknownProvider(UnknownProviderException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage()
        );

        problemDetail.setProperty("code", "UNKNOWN_PROVIDER");

        return problemDetail;
    }
}
