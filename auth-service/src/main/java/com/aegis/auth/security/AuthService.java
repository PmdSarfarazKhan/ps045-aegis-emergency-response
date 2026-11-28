package com.aegis.auth.security;

import com.aegis.auth.api.AuthRequests;
import com.aegis.auth.api.AuthResponses;
import com.aegis.auth.user.AppUser;
import com.aegis.auth.user.AppUserRepository;
import com.aegis.auth.user.UserRole;
import com.aegis.common.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtTokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    @Transactional
    public AuthResponses.UserView registerResponder(AuthRequests.Register request) {
        return createUser(request.username(), request.password(), UserRole.RESPONDER);
    }

    @Transactional
    public AuthResponses.UserView registerOfficial(AuthRequests.Register request) {
        return createUser(request.username(), request.password(), UserRole.OFFICIAL);
    }

    @Transactional(readOnly = true)
    public AuthResponses.Token login(AuthRequests.Login request) {
        AppUser user = users.findByUsername(request.username())
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password."));
        return new AuthResponses.Token(tokens.issue(user), "Bearer", tokens.getLifetimeSeconds(), view(user));
    }

    private AuthResponses.UserView createUser(String username, String password, UserRole role) {
        if (users.existsByUsername(username)) {
            throw ApiException.conflict("That username is already registered.");
        }
        AppUser saved = users.save(new AppUser(username, passwordEncoder.encode(password), role));
        return view(saved);
    }

    private AuthResponses.UserView view(AppUser user) {
        return new AuthResponses.UserView(user.getId(), user.getUsername(), user.getRole().name(), user.getCreatedAt());
    }
}
