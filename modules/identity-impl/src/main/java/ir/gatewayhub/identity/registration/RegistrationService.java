package ir.gatewayhub.identity.registration;

import ir.gatewayhub.identity.merchant.Merchant;
import ir.gatewayhub.identity.merchant.MerchantRepository;
import ir.gatewayhub.identity.user.UserAccount;
import ir.gatewayhub.identity.user.UserAccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class RegistrationService {

    private final MerchantRepository merchants;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public RegistrationService(MerchantRepository merchants, UserAccountRepository users, PasswordEncoder passwordEncoder, Clock clock, TransactionTemplate transaction) {
        this.merchants = merchants;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.transaction = transaction;
    }


    public RegisterOwner register(String merchantName, String email, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new WeakPasswordException();
        }

        Instant now = clock.instant();
        String passwordHash = passwordEncoder.encode(password);
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);

        try {
            return transaction.execute(status -> {
                Merchant merchant = merchants.save(Merchant.create(merchantName.strip(), now));
                UserAccount user = users.save(UserAccount.merchantOwner(
                        merchant.getId(),
                        normalizedEmail,
                        passwordHash,
                        now));
                return new RegisterOwner(user.getId(), merchant.getId());
            });

        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateEmailException();
        }
    }
}
