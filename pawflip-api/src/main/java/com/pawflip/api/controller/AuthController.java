package com.pawflip.api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pawflip.api.dto.ApiResponse;
import com.pawflip.api.dto.AuthResponse;
import com.pawflip.api.dto.LoginRequest;
import com.pawflip.api.dto.PlayerResponse;
import com.pawflip.api.dto.RegisterRequest;
import com.pawflip.api.security.AuthInterceptor;
import com.pawflip.api.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<PlayerResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Registration successful", authService.register(request)));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Login successful", authService.login(request));
    }

    /** Requires Authorization: Bearer &lt;token&gt;. Ends the current session. */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestAttribute(AuthInterceptor.TOKEN) String token) {

        authService.logout(token);

        return ApiResponse.ok("Logged out");
    }
}
