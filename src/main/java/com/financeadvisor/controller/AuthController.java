package com.financeadvisor.controller;

import com.financeadvisor.dto.request.LoginRequest;
import com.financeadvisor.dto.request.RegisterRequest;
import com.financeadvisor.dto.response.ApiResponse;
import com.financeadvisor.dto.response.LoginResponse;
import com.financeadvisor.dto.response.UserResponse;
import com.financeadvisor.security.JwtCookieService;
import com.financeadvisor.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtCookieService cookieService;

    public AuthController(AuthService authService, JwtCookieService cookieService) {
        this.authService = authService;
        this.cookieService = cookieService;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserResponse>> login(@Valid @RequestBody LoginRequest request) {
        return withSessionCookie(authService.authenticate(request), "Login successful");
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return withSessionCookie(authService.register(request), "Registration successful");
    }

    /** Issues a fresh cookie for the caller's still-valid session, extending its lifetime. */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<UserResponse>> refresh() {
        return withSessionCookie(authService.refresh(), "Session refreshed");
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        return ResponseEntity.ok(ApiResponse.success(authService.currentUser(), "Current user"));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Object>> logout() {
        return ResponseEntity.ok()
                .headers(cookieService.clear())
                .body(ApiResponse.success(null, "Logged out"));
    }

    private ResponseEntity<ApiResponse<UserResponse>> withSessionCookie(LoginResponse response, String message) {
        return ResponseEntity.ok()
                .headers(cookieService.issue(response.getToken()))
                .body(ApiResponse.success(response.getUser(), message));
    }
}
