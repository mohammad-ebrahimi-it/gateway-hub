package ir.gatewayhub.identity.lgoin;

import ir.gatewayhub.identity.login.InvalidCredentialsException;
import ir.gatewayhub.identity.login.LoginService;
import ir.gatewayhub.identity.session.SessionService;
import ir.gatewayhub.identity.user.UserAccount;
import ir.gatewayhub.identity.user.UserAccountRepository;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LoginServiceTest {
    private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");

    @Mock
    UserAccountRepository users;
    @Mock
    PasswordEncoder passwordEncoder;
    @Mock
    SessionService sessions;
    @Mock
    PlatformTransactionManager transactionManager;

    @Test
    void correct_password_is_rejected_after_five_failures() {
        UserAccount user = UserAccount.merchantOwner(10L, "owner@shop.ir", "password-hash", NOW);
        when(users.findByEmail("owner@shop.ir")).thenReturn(Optional.of(user));
        when(users.findByIdForUpdate(any())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(any(), any()))
                .thenAnswer(call -> "reight".equals(call.getArgument(0)));
        LoginService service = new LoginService(users, passwordEncoder, sessions,
                5, Duration.ofMinutes(15),
                new TransactionTemplate(transactionManager),
                Clock.fixed(NOW, ZoneOffset.UTC));

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.login("owner@shop.ir", "wrong"))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        assertThat(user.isLocked(NOW)).isTrue();
        assertThat(user.isLocked(NOW.plus(Duration.ofMinutes(15)))).isFalse();
        assertThatThrownBy(()-> service.login("owner@shop.ir", "right"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(sessions, never()).start(any());

    }
}
