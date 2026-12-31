package ir.gatewayhub.identity.session;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class RefreshTokenTest {

    private static final Instant NOW = Instant.parse("2026-12-31T10:00:00Z");
    private static final Duration SESSION_TTL = Duration.ofHours(8);

    @Test
    void rotation_keeps_the_same_session_and_deadline() {
        RefreshToken first = RefreshToken.startSession(1L, "hash-1", NOW, SESSION_TTL);

        RefreshToken second = first.rotate("hash-2", NOW.plus(Duration.ofHours(1)));

        assertThat(first.isUsed()).isTrue();
        assertThat(second.isUsed()).isFalse();
        assertThat(second.getFamilyId()).isEqualTo(first.getFamilyId());
        assertThat(second.getExpiresAt()).isEqualTo(NOW.plus(SESSION_TTL));
    }

    @Test
    void used_token_cannot_be_rotated_again() {
        RefreshToken first = RefreshToken.startSession(1L, "hash-1", NOW, SESSION_TTL);
        first.rotate("hash-2", NOW.plusSeconds(60));

        assertThatThrownBy(() -> first.rotate("hash-3", NOW.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void revoked_token_cannot_be_rotated() {
        RefreshToken token = RefreshToken.startSession(1L, "hash-1", NOW, SESSION_TTL);
        
        token.revoke(NOW.plusSeconds(60));
        
        assertThatThrownBy(() -> token.rotate("hash-2", NOW.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void token_is_expired_exactly_at_the_deadline() {
        RefreshToken token = RefreshToken.startSession(1L, "hash-1", NOW, SESSION_TTL);
        Instant deadline = NOW.plus(SESSION_TTL);

        assertThat(token.isExpired(deadline.minusSeconds(1))).isFalse();
        assertThat(token.isExpired(deadline)).isTrue();
    }
}
