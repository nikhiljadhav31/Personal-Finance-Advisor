package com.financeadvisor.service;

import com.financeadvisor.dto.request.LoginRequest;
import com.financeadvisor.dto.request.RegisterRequest;
import com.financeadvisor.dto.response.LoginResponse;
import com.financeadvisor.dto.response.UserResponse;

public interface AuthService {
    LoginResponse authenticate(LoginRequest request);

    LoginResponse register(RegisterRequest request);

    /** Mints a new token for the already-authenticated caller. */
    LoginResponse refresh();

    UserResponse currentUser();
}
