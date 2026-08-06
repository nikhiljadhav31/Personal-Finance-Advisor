package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.LoginRequest;
import com.financeadvisor.dto.request.RegisterRequest;
import com.financeadvisor.dto.response.LoginResponse;
import com.financeadvisor.dto.response.UserResponse;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.repository.UserRepository;
import com.financeadvisor.security.CustomUserDetails;
import com.financeadvisor.security.JwtTokenProvider;
import com.financeadvisor.service.AuthService;
import com.financeadvisor.util.CurrentUserProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;

    public AuthServiceImpl(AuthenticationManager authenticationManager,
                           JwtTokenProvider tokenProvider,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           CurrentUserProvider currentUserProvider) {
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse authenticate(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        return buildLoginResponse(tokenProvider.generateToken(authentication), principal);
    }

    @Override
    @Transactional
    public LoginResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already registered");
        }
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();
        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent registration with the same email.
            throw new BadRequestException("Email is already registered");
        }

        CustomUserDetails principal = new CustomUserDetails(user);
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        return buildLoginResponse(tokenProvider.generateToken(authentication), principal);
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse refresh() {
        CustomUserDetails principal = new CustomUserDetails(currentUserProvider.require());
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        return buildLoginResponse(tokenProvider.generateToken(authentication), principal);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse currentUser() {
        return toUserResponse(new CustomUserDetails(currentUserProvider.require()));
    }

    private LoginResponse buildLoginResponse(String token, CustomUserDetails principal) {
        return LoginResponse.builder()
                .token(token)
                .user(toUserResponse(principal))
                .build();
    }

    private UserResponse toUserResponse(CustomUserDetails principal) {
        return UserResponse.builder()
                .id(principal.getId())
                .name(principal.getName())
                .email(principal.getUsername())
                .role(principal.getRole())
                .build();
    }
}
