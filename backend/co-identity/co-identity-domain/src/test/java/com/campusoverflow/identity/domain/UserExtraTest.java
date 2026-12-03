package com.campusoverflow.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserExtraTest {

    private static final Instant NOW = Instant.parse("2026-09-01T08:00:00Z");
    private final Actor otherAdmin = new Actor(9, "root", Role.ADMIN);

    private User student() {
        return User.register("2023001217", "小明", "Ming@Campus.edu", "hash", null, null, NOW);
    }

    @Test
    void registerValidatesHashAndUsernameBoundaries() {
        assertThatThrownBy(() -> User.register("2023001217", "小明", "a@b.cn", null, null, null, NOW))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> User.register("abc", "小明", "a@b.cn", "h", null, null, NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("学号");
        assertThatThrownBy(() -> User.register("abcdefghij012345678901", "小明", "a@b.cn", "h", null, null, NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(User.register("abcd", "小明", "a@b.cn", "h", null, null, NOW).username())
                .isEqualTo("abcd");
    }

    @Test
    void registerNormalizesEmailAndRejectsBadDisplayName() {
        assertThatThrownBy(() -> User.register("20230001", "a@b", "a@b.cn", "h", null, null, NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> User.register("20230001", "小 明", "a@b.cn", "h", null, null, NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> User.register("20230001", "小明", "not-an-email", "h", null, null, NOW))
                .isInstanceOf(BusinessRuleException.class);
        User u = User.register("20230001", "小明", "ABC@CAMPUS.EDU", "h", null, null, NOW);
        assertThat(u.email()).isEqualTo("abc@campus.edu");
    }

    @Test
    void optionalFieldsAreTrimmedAndCapped() {
        User u = User.register("20230001", "小明", "a@b.cn", "h", "x".repeat(60), "   ", NOW);
        assertThat(u.college()).hasSize(50);
        assertThat(u.className()).isNull();
    }

    @Test
    void disableRequiresAdminAndNotSelf() {
        User u = student();
        u.assignId(10);
        assertThatThrownBy(() -> u.disable(new Actor(2, "s", Role.STUDENT)))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> u.disable(new Actor(10, "me", Role.ADMIN)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("自己");
        u.disable(otherAdmin);
        assertThat(u.status()).isEqualTo(UserStatus.DISABLED);
        assertThat(u.canLogin()).isFalse();
    }

    @Test
    void changeRoleRequiresAdminAndNotSelf() {
        User u = student();
        u.assignId(10);
        assertThatThrownBy(() -> u.changeRole(new Actor(2, "s", Role.STUDENT), Role.TA))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> u.changeRole(new Actor(10, "me", Role.ADMIN), Role.TA))
                .isInstanceOf(BusinessRuleException.class);
        u.changeRole(otherAdmin, Role.TEACHER);
        assertThat(u.role()).isEqualTo(Role.TEACHER);
    }

    @Test
    void assignIdAndReconstituteBehaveAsDocumented() {
        User u = student();
        assertThat(u.id()).isNull();
        u.assignId(5);
        assertThat(u.id()).isEqualTo(5L);
        assertThatThrownBy(() -> u.assignId(6)).isInstanceOf(IllegalStateException.class);

        User r = User.reconstitute(7L, "20230001", "名字", "A@B.cn", "h", Role.ADMIN,
                UserStatus.DISABLED, true, "x", "y", NOW, 3);
        assertThat(r.email()).isEqualTo("A@B.cn");
        assertThat(r.canLogin()).isFalse();
        assertThat(r.version()).isEqualTo(3);
        assertThatThrownBy(() -> r.verify(null)).isInstanceOf(ForbiddenException.class);
    }
}
