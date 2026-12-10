package ir.gatewayhub.payment.routing;

import ir.gatewayhub.payment.api.spi.ProviderCode;
import ir.gatewayhub.payment.routing.Exceptions.UnknownProviderException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProviderRegistryTest {

    @Test
    void rejectUnknownCode() {
        var registry = new ProviderRegistry(List.of());

        assertThatThrownBy(() -> registry.get(new ProviderCode("saman")))
                .isInstanceOf(UnknownProviderException.class)
                .hasMessageContaining("saman");

    }

}