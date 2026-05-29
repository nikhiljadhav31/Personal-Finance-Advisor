package com.financeadvisor.service;

import com.financeadvisor.dto.request.LoginRequest;
import com.financeadvisor.dto.request.RegisterRequest;
import com.financeadvisor.dto.response.LoginResponse;

public interface AuthService {
    LoginResponse authenticate(LoginRequest request);
    LoginResponse register(RegisterRequest request);
}
