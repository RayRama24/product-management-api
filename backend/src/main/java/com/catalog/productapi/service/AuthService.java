package com.catalog.productapi.service;

import com.catalog.productapi.config.AsyncConfig;
import com.catalog.productapi.dto.auth.AuthResponse;
import com.catalog.productapi.dto.auth.LoginRequest;
import com.catalog.productapi.dto.auth.RegisterRequest;
import com.catalog.productapi.entity.User;
import com.catalog.productapi.exception.DuplicateResourceException;
import com.catalog.productapi.exception.InvalidCredentialsException;
import com.catalog.productapi.repository.UserRepository;
import com.catalog.productapi.security.JwtService;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles asynchronous user registration and login using BCrypt password hashing and JWT issuance.
 */
@Service
public class AuthService {

    private static final Logger log = LogManager.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    @Transactional
    public CompletableFuture<AuthResponse> register(RegisterRequest request) {
        String normalizedUsername = request.getUsername().trim();
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        log.info("Processing registration for username='{}'", normalizedUsername);

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new DuplicateResourceException("Username '" + normalizedUsername + "' is already taken");
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("Email '" + normalizedEmail + "' is already registered");
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("ROLE_USER");

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved.getUsername(), saved.getRole());

        log.info("Registered user id={} username='{}'", saved.getId(), saved.getUsername());
        return CompletableFuture.completedFuture(new AuthResponse(
                token,
                saved.getUsername(),
                saved.getEmail(),
                saved.getRole(),
                jwtService.getExpirationMs()
        ));
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    @Transactional(readOnly = true)
    public CompletableFuture<AuthResponse> login(LoginRequest request) {
        String normalizedUsername = request.getUsername().trim();
        log.info("Processing login attempt for username='{}'", normalizedUsername);

        User user = userRepository.findByUsername(normalizedUsername)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid username or password");
        }

        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        log.info("User '{}' authenticated successfully", user.getUsername());

        return CompletableFuture.completedFuture(new AuthResponse(
                token,
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                jwtService.getExpirationMs()
        ));
    }
}
