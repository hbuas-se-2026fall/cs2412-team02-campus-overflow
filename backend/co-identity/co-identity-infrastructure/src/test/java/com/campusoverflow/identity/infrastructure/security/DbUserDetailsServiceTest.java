package com.campusoverflow.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.campusoverflow.identity.domain.User;
import com.campusoverflow.identity.domain.UserRepository;
import com.campusoverflow.identity.domain.UserStatus;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
class DbUserDetailsServiceTest {

    @Mock
    private UserRepository users;

    private DbUserDetailsService service;

    @BeforeEach
    void setUp() {
        service = new DbUserDetailsService(users);
    }

    @Test
    void loadsActiveUserAsSecurityUser() {
        User user = User.reconstitute(10L, "2023001217", "小明", "a@b.cn", "hash",
                Role.STUDENT, UserStatus.ACTIVE, true, null, null, Instant.now(), 0);
        given(users.findByUsername("2023001217")).willReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername("2023001217");

        assertThat(details.getUsername()).isEqualTo("2023001217");
        assertThat(details.getPassword()).isEqualTo("hash");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details).isInstanceOf(SecurityUser.class);
    }

    @Test
    void missingUserThrowsUsernameNotFoundException() {
        given(users.findByUsername("nobody")).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("nobody"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
