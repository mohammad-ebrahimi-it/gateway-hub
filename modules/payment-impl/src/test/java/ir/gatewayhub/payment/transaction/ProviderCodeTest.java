package ir.gatewayhub.payment.transaction;

import ir.gatewayhub.payment.api.spi.ProviderCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ProviderCodeTest {

    @Test
    void null_or_blank_code_is_rejected() {
        assertThatThrownBy(() -> new ProviderCode(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProviderCode("  ")).isInstanceOf(IllegalArgumentException.class);
    }
}
