package com.aegis.auth.api;

import com.aegis.auth.security.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponses.UserView register(@Valid @RequestBody AuthRequests.Register request) {
        return authService.registerResponder(request);
    }

    @PostMapping("/login")
    public AuthResponses.Token login(@Valid @RequestBody AuthRequests.Login request) {
        return authService.login(request);
    }

    @PostMapping("/officials")
    @PreAuthorize("hasRole('OFFICIAL')")
    public AuthResponses.UserView registerOfficial(@Valid @RequestBody AuthRequests.Register request) {
        return authService.registerOfficial(request);
    }
}
