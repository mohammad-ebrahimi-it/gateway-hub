package ir.gatewayhub.identity.session;

import ir.gatewayhub.identity.login.InvalidCredentialsException;
import ir.gatewayhub.identity.token.AccessTokenIssuer;
import ir.gatewayhub.identity.user.UserAccount;
import ir.gatewayhub.identity.user.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class SessionService {

    private final RefreshTokenRepository tokens;
    private final UserAccountRepository users;
    private final RefreshTokenGenerator generator;
    private final AccessTokenIssuer issuer;
    private final TransactionTemplate transaction;
    private final Clock clock;
    private final Duration sessionTtl;

    public SessionService(RefreshTokenRepository tokens, UserAccountRepository users,
                          RefreshTokenGenerator generator, AccessTokenIssuer issuer,
                          TransactionTemplate transaction, Clock clock,
                          @Value("${identity.session.ttl:8h}") Duration sessionTtl) {
        this.tokens = tokens;
        this.users = users;
        this.generator = generator;
        this.issuer = issuer;
        this.transaction = transaction;
        this.clock = clock;
        this.sessionTtl = sessionTtl;
    }

    public TokenPair start(UserAccount user) {
        String rawToke = generator.generate();
        RefreshToken token = RefreshToken.startSession(user.getId(), generator.hash(rawToke), clock.instant(), sessionTtl);
        tokens.save(token);

        return new TokenPair(issuer.issue(user), rawToke, token.getExpiresAt());
    }

    public TokenPair refresh(String rawToken) {
        Optional<TokenPair> result;
        try {
            result = transaction.execute(status -> rotate(rawToken));
        } catch (OptimisticLockingFailureException exception) {
            throw new RefreshConflictException();
        }

        if (result.isEmpty()) {
            throw new InvalidRefreshTokenException();
        }

        return result.get();
    }

    public void logout(String rawToken) {
        try {
            transaction.executeWithoutResult(status -> {
                tokens.findByTokenHash(generator.hash(rawToken))
                        .ifPresent(token -> revokeFamily(token.getFamilyId(), clock.instant()));
            });
        } catch (OptimisticLockingFailureException exception) {{
            throw new RefreshConflictException();
        }}
    }

    public void revokeAllForUser(Long userId) {
       try {
           transaction.executeWithoutResult(status -> {
               Instant now = clock.instant();
               for (RefreshToken token : tokens.findAllByUserId(userId)) {
                   token.revoke(now);
               }
           });
       } catch (OptimisticLockingFailureException exception) {
           throw new RefreshConflictException();
       }

    }

    private Optional<TokenPair> rotate(String newToken) {
        Instant now = clock.instant();

        Optional<RefreshToken> found = tokens.findByTokenHash(generator.hash(newToken));

        if (found.isEmpty()) {
            return Optional.empty();
        }

        RefreshToken current = found.get();

        if (current.isUsed()) {
            revokeFamily(current.getFamilyId(), now);
            return Optional.empty();
        }

        if (current.isRevoked() || current.isExpired(now)) {
            return Optional.empty();
        }

        UserAccount user = users.findById(current.getUserId()).orElseThrow();

        if (!user.isActive()) {
            revokeFamily(current.getFamilyId(), now);
            return Optional.empty();
        }

        String newRawToken = generator.generate();

        RefreshToken next = current.rotate(generator.hash(newRawToken), now);
        tokens.save(next);

        return Optional.of(new TokenPair(issuer.issue(user), newRawToken, next.getExpiresAt()));
    }

    private void revokeFamily(String familyId, Instant now) {
        for (RefreshToken token : tokens.findByFamilyId(familyId)) {
            token.revoke(now);
        }
    }
}
