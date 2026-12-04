package com.campusoverflow.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import org.junit.jupiter.api.Test;

class SecurityUserTest {

    @Test
    void exposesMinimalActorAndAuthority() {
        SecurityUser user = new SecurityUser(7L, "2023001217", "hash", "小明", Role.TEACHER, true);

        assertThat(user.getUserId()).isEqualTo(7L);
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_TEACHER");
        Actor actor = user.toActor();
        assertThat(actor.userId()).isEqualTo(7L);
        assertThat(actor.role()).isEqualTo(Role.TEACHER);
        assertThat(actor.displayName()).isEqualTo("小明");
    }

    @Test
    void erasesCredentials() {
        SecurityUser user = new SecurityUser(7L, "2023001217", "hash", "小明", Role.STUDENT, false);

        assertThat(user.isEnabled()).isFalse();
        user.eraseCredentials();
        assertThat(user.getPassword()).isNull();
    }
}
