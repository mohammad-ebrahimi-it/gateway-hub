package ir.gatewayhub.identity.login;

import ir.gatewayhub.identity.session.SessionService;
import ir.gatewayhub.identity.session.TokenPair;
import ir.gatewayhub.identity.token.AccessToken;
import ir.gatewayhub.identity.token.AccessTokenIssuer;
import ir.gatewayhub.identity.user.UserAccount;
import ir.gatewayhub.identity.user.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class LoginService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessions;
    private final String dummyHash;
    private final int maxFailures;
    private final Duration lockDuration;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public LoginService(UserAccountRepository users, PasswordEncoder passwordEncoder, SessionService sessions,
                        @Value("${identity.login.max-failures:5}") int maxFailures,
                        @Value("${identity.login.lock-duration:15m}") Duration lockDuration, TransactionTemplate transaction, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.sessions = sessions;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
        this.maxFailures = maxFailures;
        this.lockDuration = lockDuration;
        this.transaction = transaction;
        this.clock = clock;
    }

    public TokenPair login(String email, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidCredentialsException();
        }

        Optional<UserAccount> found = users.findByEmail(UserAccount.normalizeEmail(email));

        String hash = found.isPresent() ? found.get().getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(password, hash);

        if (found.isEmpty()) {
            throw new InvalidCredentialsException();
        }

        Long userId = found.get().getId();
        Optional<UserAccount> accepted = transaction.execute(status -> recordAttempt(userId, passwordMatches));

        if (accepted.isEmpty()) {
            throw new InvalidCredentialsException();
        }

        return sessions.start(accepted.get());
    }

    private Optional<UserAccount> recordAttempt(Long userId, boolean passwordMatch) {
        Instant now = clock.instant();

        UserAccount user = users.findByIdForUpdate(userId).orElseThrow();

        if (!user.isActive() || user.isLocked(now)) {
            return Optional.empty();
        }

        if (!passwordMatch) {
            user.recordFailedLogin(now, maxFailures, lockDuration);
            return Optional.empty();
        }
        user.recordSuccessfulLogin();

        return Optional.of(user);
    }
}
