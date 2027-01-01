package ir.gatewayhub.identity.session;

import ir.gatewayhub.identity.token.AccessToken;
import ir.gatewayhub.identity.token.AccessTokenIssuer;
import ir.gatewayhub.identity.user.UserAccount;
import ir.gatewayhub.identity.user.UserAccountRepository;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SessionServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");
    private static final Duration TTL = Duration.ofHours(8);

    @Mock
    RefreshTokenRepository tokens;
    @Mock
    UserAccountRepository users;
    @Mock
    AccessTokenIssuer issuer;
    @Mock
    PlatformTransactionManager transactionManager;

    private final RefreshTokenGenerator generator = new RefreshTokenGenerator();
    private SessionService service;

    @BeforeEach
    void setUp() {
        service = new SessionService(tokens, users, generator, issuer,
        new TransactionTemplate(transactionManager), Clock.fixed(NOW, ZoneOffset.UTC), TTL);
    }

    @Test
    void reused_token_revokes_the_whole_family_and_commits() {
        RefreshToken old = RefreshToken.startSession(1L, generator.hash("old"), NOW, TTL);
        RefreshToken latest = old.rotate("hash-2", NOW);
        when(tokens.findByTokenHash(generator.hash("old"))).thenReturn(Optional.of(old));
        when(tokens.findByFamilyId(old.getFamilyId())).thenReturn(List.of(old, latest));

        assertThatThrownBy(() -> service.refresh("old"))
                .isInstanceOf(InvalidRefreshTokenException.class);

        assertThat(old.isRevoked()).isTrue();
        assertThat(latest.isRevoked()).isTrue();
        verify(transactionManager).commit(any());
        verify(transactionManager, never()).rollback(any());
    }

    @Test
    void version_conflict_becomes_refresh_conflict() {
        when(tokens.findByTokenHash(generator.hash("unknown"))).thenReturn(Optional.empty());
        doThrow(new OptimisticLockingFailureException("conflict"))
                .when(transactionManager).commit(any());

        assertThatThrownBy(() -> service.refresh("unknown"))
                .isInstanceOf(RefreshConflictException.class);
    }

    @Test
    void refresh_saves_a_new_hash() {
        RefreshToken current = RefreshToken.startSession(1L, generator.hash("old"), NOW, TTL);
        UserAccount user = UserAccount.merchantOwner(10L, "owner@shop.ir", "password-hash", NOW);
        when(tokens.findByTokenHash(generator.hash("old"))).thenReturn(Optional.of(current));
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(issuer.issue(user)).thenReturn(new AccessToken("jwt", 600));

        TokenPair pair = service.refresh("old");

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(tokens).save(saved.capture());
        assertThat(pair.refreshToken()).isNotEqualTo("old");
        assertThat(saved.getValue().getTokenHash())
                .isEqualTo(generator.hash(pair.refreshToken()));
    }

    @Test
    void revoke_all_for_user_revokes_and_commits() {
        RefreshToken phone = RefreshToken.startSession(1L, "hash-phone", NOW, TTL);
        RefreshToken laptop = RefreshToken.startSession(1L, "hash-laptop", NOW, TTL);
        when(tokens.findAllByUserId(1L)).thenReturn(List.of(phone, laptop));

        service.revokeAllForUser(1L);

        assertThat(phone.isRevoked()).isTrue();
        assertThat(laptop.isRevoked()).isTrue();
        verify(transactionManager).commit(any());
    }

}
