package com.aegis.auth.config;

import com.aegis.auth.user.AppUser;
import com.aegis.auth.user.AppUserRepository;
import com.aegis.auth.user.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class OfficialAccountInitializer {
    @Bean
    ApplicationRunner initializeOfficialAccount(AppUserRepository users, PasswordEncoder encoder,
                                                @Value("${INITIAL_OFFICIAL_USERNAME:}") String username,
                                                @Value("${INITIAL_OFFICIAL_PASSWORD:}") String password) {
        return args -> {
            if (!username.isBlank() && !password.isBlank() && !users.existsByUsername(username)) {
                if (password.length() < 12) {
                    throw new IllegalStateException("INITIAL_OFFICIAL_PASSWORD must be at least 12 characters.");
                }
                users.save(new AppUser(username, encoder.encode(password), UserRole.OFFICIAL));
            }
        };
    }
}
