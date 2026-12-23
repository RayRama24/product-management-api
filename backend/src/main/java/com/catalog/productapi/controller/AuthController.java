package com.catalog.productapi.controller;

import com.catalog.productapi.dto.ApiResponse;
import com.catalog.productapi.dto.auth.AuthResponse;
import com.catalog.productapi.dto.auth.LoginRequest;
import com.catalog.productapi.dto.auth.RegisterRequest;
import com.catalog.productapi.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for user registration and login.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "User registration and JWT login endpoints")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user account")
    public CompletableFuture<ResponseEntity<ApiResponse<AuthResponse>>> register(
            @Valid @RequestBody RegisterRequest request) {
        return authService.register(request)
                .thenApply(auth -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ApiResponse.ok("User registered successfully", auth)));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and obtain JWT token")
    public CompletableFuture<ResponseEntity<ApiResponse<AuthResponse>>> login(
            @Valid @RequestBody LoginRequest request) {
        return authService.login(request)
                .thenApply(auth -> ResponseEntity.ok(ApiResponse.ok("Login successful", auth)));
    }
}
