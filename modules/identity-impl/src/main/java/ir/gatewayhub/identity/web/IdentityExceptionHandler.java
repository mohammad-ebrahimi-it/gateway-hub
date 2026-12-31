package ir.gatewayhub.identity.web;

import ir.gatewayhub.identity.login.InvalidCredentialsException;
import ir.gatewayhub.identity.registration.DuplicateEmailException;
import ir.gatewayhub.identity.registration.WeakPasswordException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "ir.gatewayhub.identity")
public class IdentityExceptionHandler {

    @ExceptionHandler(DuplicateEmailException.class)
    ProblemDetail duplicateEmail() {
        return problem(HttpStatus.CONFLICT, "DUPLICATE_EMAIL");
    }

    @ExceptionHandler(WeakPasswordException.class)
    ProblemDetail weakPassword() {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_PASSWORD");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation() {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDATION_FAILED");
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail invalidCredentials() {
        return problem(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
    }

    private ProblemDetail problem(HttpStatus status, String code) {
        ProblemDetail detail = ProblemDetail.forStatus(status);
        detail.setProperty("code", code);

        return detail;
    }
}
