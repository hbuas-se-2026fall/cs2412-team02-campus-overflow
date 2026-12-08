package com.campusoverflow.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class BCryptPasswordHasherTest {

    @Mock
    private PasswordEncoder encoder;

    private BCryptPasswordHasher hasher;

    @BeforeEach
    void setUp() {
        hasher = new BCryptPasswordHasher(encoder);
    }

    @Test
    void hashDelegatesToEncoder() {
        given(encoder.encode("Passw0rd!")).willReturn("$2a$10$hash");
        assertThat(hasher.hash("Passw0rd!")).isEqualTo("$2a$10$hash");
    }

    @Test
    void matchesDelegatesToEncoder() {
        given(encoder.matches("Passw0rd!", "$2a$10$hash")).willReturn(true);
        assertThat(hasher.matches("Passw0rd!", "$2a$10$hash")).isTrue();
    }
}
