package com.ninjarpg.controller;

import com.ninjarpg.dto.*;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    private final AuthContext authContext;
    public AuthController(AuthService auth, AuthContext authContext) { this.auth = auth; this.authContext = authContext; }
    @GetMapping("/me")
    public AuthResponse me() { return auth.me(authContext.currentUserId()); }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) { return auth.register(req); }
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) { return auth.login(req.email(), req.password()); }
    @PostMapping("/refresh")
    public AuthResponse refresh(@RequestBody Map<String, String> body) { return auth.refresh(body.get("refreshToken")); }
}
