package ir.gatewayhub.payment.httplog;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class SensitiveDataMaskerTest {

    @Test
    void hides_pay_token_and_card_number() {
        String masked = SensitiveDataMasker.mask(
                "callbackUrl=http://x/callback/abc123, card=6037991234567890");

        assertThat(masked).isEqualTo("callbackUrl=http://x/callback/***, card=603799******7890");
    }
}
