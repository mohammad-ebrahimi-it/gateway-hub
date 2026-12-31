package ir.gatewayhub.identity.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String merchantName,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 10, max = 72) String password) {

    @Override
    public String toString() {
        return "RegisterRequest[merchantName=" + merchantName + ", password=***]";
    }

}
