package ir.gatewayhub.config.web;

import ir.gatewayhub.config.gateway.GatewayNotFoundException;
import ir.gatewayhub.config.token.TokenNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "ir.gatewayhub.config")
public class ConfigExceptionHandler {

    @ExceptionHandler(GatewayNotFoundException.class)
    ProblemDetail gatewayNotFound() {
        return problem(HttpStatus.NOT_FOUND, "GATEWAY_NOT_FOUND");
    }

    @ExceptionHandler(TokenNotFoundException.class)
    ProblemDetail tokeNotFound() {
        return problem(HttpStatus.NOT_FOUND, "TOKEN_NOT_FOUND");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalid() {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDATION_FAILED");
    }


    private ProblemDetail problem(HttpStatus status, String code) {
        ProblemDetail detail = ProblemDetail.forStatus(status);
        detail.setProperty("code", code);

        return detail;
    }
}
