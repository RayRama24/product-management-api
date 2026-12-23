package com.catalog.productapi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.catalog.productapi.dto.auth.AuthResponse;
import com.catalog.productapi.dto.auth.LoginRequest;
import com.catalog.productapi.dto.auth.RegisterRequest;
import com.catalog.productapi.entity.User;
import com.catalog.productapi.exception.DuplicateResourceException;
import com.catalog.productapi.exception.InvalidCredentialsException;
import com.catalog.productapi.repository.UserRepository;
import com.catalog.productapi.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_createsUserAndReturnsToken() {
        RegisterRequest req = new RegisterRequest("john", "John@Example.com", "password123");
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateToken("john", "ROLE_USER")).thenReturn("mock-jwt");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse res = authService.register(req).join();

        assertEquals("mock-jwt", res.getToken());
        assertEquals("john", res.getUsername());
        assertEquals("john@example.com", res.getEmail());
        assertEquals("Bearer", res.getTokenType());
    }

    @Test
    void register_whenUsernameTaken_throwsDuplicate() {
        when(userRepository.existsByUsername("john")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () ->
                authService.register(new RegisterRequest("john", "john@example.com", "password123")));
    }

    @Test
    void register_whenEmailTaken_throwsDuplicate() {
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () ->
                authService.register(new RegisterRequest("john", "john@example.com", "password123")));
    }

    @Test
    void login_withValidCredentials_returnsToken() {
        User user = new User();
        user.setId(1L);
        user.setUsername("john");
        user.setEmail("john@example.com");
        user.setPassword("hashed");
        user.setRole("ROLE_USER");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(jwtService.generateToken("john", "ROLE_USER")).thenReturn("mock-jwt");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse res = authService.login(new LoginRequest("john", "password123")).join();

        assertEquals("mock-jwt", res.getToken());
        assertEquals("john", res.getUsername());
    }

    @Test
    void login_whenUserNotFound_throwsInvalidCredentials() {
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () ->
                authService.login(new LoginRequest("unknown", "password123")));
    }

    @Test
    void login_whenPasswordMismatch_throwsInvalidCredentials() {
        User user = new User();
        user.setUsername("john");
        user.setPassword("hashed");
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () ->
                authService.login(new LoginRequest("john", "wrong")));
    }
}
