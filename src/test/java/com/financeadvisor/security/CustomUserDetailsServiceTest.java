package com.financeadvisor.security;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    private CustomUserDetailsService service;

    @BeforeEach
    void setUp() {
        service = new CustomUserDetailsService(userRepository);
    }

    @Test
    void loadUserByUsernameWrapsUserEntity() {
        User user = TestAuthentication.user();
        when(userRepository.findByEmail(TestAuthentication.EMAIL)).thenReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername(TestAuthentication.EMAIL);

        assertThat(details.getUsername()).isEqualTo(TestAuthentication.EMAIL);
        assertThat(details.getPassword()).isEqualTo(user.getPassword());
        assertThat(details.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void loadUserByUsernameFailsForUnknownEmail() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("nobody@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("nobody@example.com");
    }

    @Test
    void loadUserEntityByEmailReturnsEntity() {
        User user = TestAuthentication.user();
        when(userRepository.findByEmail(TestAuthentication.EMAIL)).thenReturn(Optional.of(user));

        assertThat(service.loadUserEntityByEmail(TestAuthentication.EMAIL)).isSameAs(user);
    }

    @Test
    void loadUserEntityByEmailFailsForUnknownEmail() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserEntityByEmail("nobody@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
