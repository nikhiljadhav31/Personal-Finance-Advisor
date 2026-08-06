package com.financeadvisor.serviceImpl;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.dto.request.LoginRequest;
import com.financeadvisor.dto.request.RegisterRequest;
import com.financeadvisor.dto.response.LoginResponse;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.repository.UserRepository;
import com.financeadvisor.security.JwtTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(authenticationManager, tokenProvider, userRepository, passwordEncoder);
    }

    @AfterEach
    void tearDown() {
        TestAuthentication.clear();
    }

    private Authentication authentication(String email) {
        return new UsernamePasswordAuthenticationToken(email, "password", List.of());
    }

    private LoginRequest loginRequest() {
        LoginRequest request = new LoginRequest();
        request.setEmail(TestAuthentication.EMAIL);
        request.setPassword("password");
        return request;
    }

    private RegisterRequest registerRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test User");
        request.setEmail(TestAuthentication.EMAIL);
        request.setPassword("password");
        return request;
    }

    @Test
    void authenticateReturnsTokenAndUserAndPopulatesSecurityContext() {
        Authentication authentication = authentication(TestAuthentication.EMAIL);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(tokenProvider.generateToken(authentication)).thenReturn("jwt-token");
        when(userRepository.findByEmail(TestAuthentication.EMAIL))
                .thenReturn(Optional.of(TestAuthentication.user()));

        LoginResponse response = service.authenticate(loginRequest());

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUser().getEmail()).isEqualTo(TestAuthentication.EMAIL);
        assertThat(response.getUser().getRole()).isEqualTo("USER");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(authentication);
    }

    @Test
    void authenticateFailsWhenUserRecordIsMissing() {
        Authentication authentication = authentication(TestAuthentication.EMAIL);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(userRepository.findByEmail(TestAuthentication.EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.authenticate(loginRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    void authenticatePropagatesBadCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> service.authenticate(loginRequest()))
                .isInstanceOf(BadCredentialsException.class);
        verify(tokenProvider, never()).generateToken(any());
    }

    @Test
    void registerEncodesPasswordAndReturnsToken() {
        Authentication authentication = authentication(TestAuthentication.EMAIL);
        when(userRepository.existsByEmail(TestAuthentication.EMAIL)).thenReturn(false);
        when(passwordEncoder.encode("password")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(tokenProvider.generateToken(authentication)).thenReturn("jwt-token");

        LoginResponse response = service.register(registerRequest());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("hashed");
        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUser().getId()).isEqualTo(1L);
        assertThat(response.getUser().getName()).isEqualTo("Test User");
    }

    @Test
    void registerRejectsExistingEmail() {
        when(userRepository.existsByEmail(TestAuthentication.EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> service.register(registerRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Email is already registered");
        verify(userRepository, never()).save(any());
    }
}
