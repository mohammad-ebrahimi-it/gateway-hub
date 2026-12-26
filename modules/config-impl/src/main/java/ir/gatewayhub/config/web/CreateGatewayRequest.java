package ir.gatewayhub.config.web;

import ir.gatewayhub.config.gateway.Currency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateGatewayRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 253)
        @Pattern(regexp = "[a-z0-9-]+(\\.[a-z0-9-]+)*") String domain,
        @NotNull Currency defaultCurrency
        ) {
}
