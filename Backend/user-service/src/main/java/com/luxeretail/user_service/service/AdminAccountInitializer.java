package com.luxeretail.user_service.service;

import com.luxeretail.user_service.model.UserAccount;
import com.luxeretail.user_service.model.UserRole;
import com.luxeretail.user_service.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminAccountInitializer(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.bootstrap-admin.email:}") String email,
            @Value("${app.security.bootstrap-admin.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Set both BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD");
        }
        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (passwordBytes < 8 || passwordBytes > 72) {
            throw new IllegalStateException("Bootstrap administrator password must be 8 to 72 UTF-8 bytes");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        UserAccount account = users.findByEmail(normalizedEmail).orElseGet(() -> {
            UserAccount newAccount = new UserAccount();
            newAccount.setEmail(normalizedEmail);
            newAccount.setFirstName("Store");
            newAccount.setLastName("Administrator");
            newAccount.setPasswordHash(passwordEncoder.encode(password));
            return newAccount;
        });
        account.setRole(UserRole.ADMIN);
        users.save(account);
    }
}
