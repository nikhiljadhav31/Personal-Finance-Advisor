package com.financeadvisor.security;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CustomUserDetailsTest {

    @Test
    void exposesUserFieldsAndRoleAuthority() {
        User user = TestAuthentication.user();
        user.setRole(Role.ADMIN);

        CustomUserDetails details = new CustomUserDetails(user);

        assertThat(details.getId()).isEqualTo(user.getId());
        assertThat(details.getName()).isEqualTo(user.getName());
        assertThat(details.getUsername()).isEqualTo(user.getEmail());
        assertThat(details.getPassword()).isEqualTo(user.getPassword());
        assertThat(details.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ADMIN");
        assertThat(details.isAccountNonExpired()).isTrue();
        assertThat(details.isCredentialsNonExpired()).isTrue();
    }

    @Test
    void lockedUserIsDisabledAndAccountLocked() {
        User user = TestAuthentication.user();
        user.setIsLocked(true);

        CustomUserDetails details = new CustomUserDetails(user);

        assertThat(details.isEnabled()).isFalse();
        assertThat(details.isAccountNonLocked()).isFalse();
    }

    @Test
    void nullLockFlagIsTreatedAsUnlocked() {
        User user = TestAuthentication.user();
        user.setIsLocked(null);

        CustomUserDetails details = new CustomUserDetails(user);

        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void equalityIsBasedOnUserId() {
        CustomUserDetails first = new CustomUserDetails(TestAuthentication.user(1L, "a@example.com"));
        CustomUserDetails same = new CustomUserDetails(TestAuthentication.user(1L, "b@example.com"));
        CustomUserDetails other = new CustomUserDetails(TestAuthentication.user(2L, "a@example.com"));

        assertThat(first).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(first).isNotEqualTo(other).isNotEqualTo("not-user-details");
    }
}
