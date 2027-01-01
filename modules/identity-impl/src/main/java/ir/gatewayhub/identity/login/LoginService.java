package ir.gatewayhub.identity.login;

import ir.gatewayhub.identity.session.SessionService;
import ir.gatewayhub.identity.session.TokenPair;
import ir.gatewayhub.identity.token.AccessToken;
import ir.gatewayhub.identity.token.AccessTokenIssuer;
import ir.gatewayhub.identity.user.UserAccount;
import ir.gatewayhub.identity.user.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

@Service
public class LoginService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessions;
    private final String dummyHash;

    public LoginService(UserAccountRepository users, PasswordEncoder passwordEncoder, SessionService sessions) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.sessions = sessions;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public TokenPair login(String email, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidCredentialsException();
        }

        Optional<UserAccount> found = users.findByEmail(UserAccount.normalizeEmail(email));

        String hash = found.isPresent() ? found.get().getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(password, hash);

        if (found.isEmpty() || !passwordMatches || !found.get().isActive()) {
            throw new InvalidCredentialsException();
        }

        return sessions.start(found.get());
    }
}
