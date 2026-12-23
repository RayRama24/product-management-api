package com.catalog.productapi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalog.productapi.dto.auth.AuthResponse;
import com.catalog.productapi.dto.auth.LoginRequest;
import com.catalog.productapi.dto.auth.RegisterRequest;
import com.catalog.productapi.exception.DuplicateResourceException;
import com.catalog.productapi.exception.GlobalExceptionHandler;
import com.catalog.productapi.exception.InvalidCredentialsException;
import com.catalog.productapi.security.CustomUserDetailsService;
import com.catalog.productapi.security.JwtAuthenticationFilter;
import com.catalog.productapi.security.JwtService;
import com.catalog.productapi.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @DisplayName("POST /api/auth/register creates account and returns JWT")
    void register_returns201() throws Exception {
        RegisterRequest req = new RegisterRequest("alice", "alice@example.com", "secret123");
        AuthResponse res = new AuthResponse("jwt-token", "alice", "alice@example.com", "ROLE_USER", 3600000L);
        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(CompletableFuture.completedFuture(res));

        MvcResult mvcResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.username").value("alice"));
    }

    @Test
    @DisplayName("POST /api/auth/register returns 409 when user already exists")
    void register_duplicateUser_returns409() throws Exception {
        RegisterRequest req = new RegisterRequest("alice", "alice@example.com", "secret123");
        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(CompletableFuture.failedFuture(new DuplicateResourceException("Username 'alice' is already taken")));

        MvcResult mvcResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("POST /api/auth/register returns 400 on invalid input")
    void register_invalidInput_returns400() throws Exception {
        RegisterRequest req = new RegisterRequest("ab", "not-an-email", "123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.username").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    @Test
    @DisplayName("POST /api/auth/login returns 200 with JWT token")
    void login_returns200() throws Exception {
        LoginRequest req = new LoginRequest("alice", "secret123");
        AuthResponse res = new AuthResponse("jwt-token", "alice", "alice@example.com", "ROLE_USER", 3600000L);
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(CompletableFuture.completedFuture(res));

        MvcResult mvcResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").value("jwt-token"));
    }

    @Test
    @DisplayName("POST /api/auth/login returns 401 on bad credentials")
    void login_invalidCredentials_returns401() throws Exception {
        LoginRequest req = new LoginRequest("alice", "wrongpass");
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(CompletableFuture.failedFuture(new InvalidCredentialsException("Invalid username or password")));

        MvcResult mvcResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
