package com.financeadvisor.controller;

import com.financeadvisor.dto.request.LoginRequest;
import com.financeadvisor.dto.request.RegisterRequest;
import com.financeadvisor.dto.response.LoginResponse;
import com.financeadvisor.dto.response.UserResponse;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static com.financeadvisor.controller.ControllerTestSupport.json;
import static com.financeadvisor.controller.ControllerTestSupport.mockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mockMvc(new AuthController(authService));
    }

    private LoginResponse loginResponse() {
        return LoginResponse.builder()
                .token("jwt-token")
                .user(UserResponse.builder().id(1L).name("Test User").email("user@example.com").role("USER").build())
                .build();
    }

    @Test
    void loginReturnsTokenPayload() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("password");
        when(authService.authenticate(any(LoginRequest.class))).thenReturn(loginResponse());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.user.email").value("user@example.com"));
    }

    @Test
    void loginRejectsInvalidEmailWithoutCallingService() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("not-an-email");
        request.setPassword("password");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")));
        verify(authService, never()).authenticate(any());
    }

    @Test
    void registerReturnsTokenPayload() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test User");
        request.setEmail("user@example.com");
        request.setPassword("password");
        when(authService.register(any(RegisterRequest.class))).thenReturn(loginResponse());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Registration successful"))
                .andExpect(jsonPath("$.data.user.role").value("USER"));
    }

    @Test
    void registerRejectsShortPassword() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test User");
        request.setEmail("user@example.com");
        request.setPassword("123");

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("password")));
        verify(authService, never()).register(any());
    }

    @Test
    void duplicateEmailIsReportedAsBadRequest() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test User");
        request.setEmail("user@example.com");
        request.setPassword("password");
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new BadRequestException("Email is already registered"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Email is already registered"));
    }
}
