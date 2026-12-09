package com.campusoverflow.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.campusoverflow.identity.api.event.UserRegisteredEvent;
import com.campusoverflow.identity.domain.PasswordHasher;
import com.campusoverflow.identity.domain.User;
import com.campusoverflow.identity.domain.UserRepository;
import com.campusoverflow.shared.audit.AuditTrail;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.domain.NotFoundException;
import com.campusoverflow.shared.event.IntegrationEvent;
import com.campusoverflow.shared.event.IntegrationEventPublisher;
import com.campusoverflow.shared.page.PageRequest;
import com.campusoverflow.shared.page.PageResult;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-01T08:00:00Z");
    private static final Actor ADMIN = new Actor(1, "admin", Role.ADMIN);

    @Mock
    private UserRepository users;
    @Mock
    private PasswordHasher hasher;
    @Mock
    private IntegrationEventPublisher events;
    @Mock
    private AuditTrail audit;
    @Mock
    private UserSessionInvalidator sessions;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private AdminUserService service;

    @BeforeEach
    void setUp() {
        service = new AdminUserService(users, hasher, events, audit, sessions, clock);
    }

    @Test
    void listByVerificationRequiresAdmin() {
        assertThatThrownBy(() -> service.listByVerification(
                new Actor(2, "alice", Role.STUDENT), false, new PageRequest(1, 10)))
                .isInstanceOf(ForbiddenException.class)
                .hasFieldOrPropertyWithValue("code", "ID-3001");
    }

    @Test
    void listByVerificationMasksUsername() {
        User user = User.reconstitute(10L, "2023001217", "小明", "a@b.cn", "h",
                Role.STUDENT, com.campusoverflow.identity.domain.UserStatus.ACTIVE, false, null, null, NOW, 0);
        given(users.findByVerified(eq(false), any(PageRequest.class)))
                .willReturn(new PageResult<>(List.of(user), 1, 1, 10));

        var result = service.listByVerification(ADMIN, false, new PageRequest(1, 10));

        UserView view = result.items().get(0);
        assertThat(view.maskedUsername()).isEqualTo("2023****17");
    }

    @Test
    void verifySavesUserAndWritesAudit() {
        User user = User.reconstitute(10L, "2023001217", "小明", "a@b.cn", "h",
                Role.STUDENT, com.campusoverflow.identity.domain.UserStatus.ACTIVE, false, null, null, NOW, 0);
        given(users.findById(10L)).willReturn(Optional.of(user));

        service.verify(ADMIN, 10L);

        assertThat(user.verified()).isTrue();
        then(users).should().save(user);
        then(audit).should().record("USER_VERIFIED", 1L, "USER", "10", null);
    }

    @Test
    void createStaffPublishesEventAndMasksAuditDetail() {
        given(hasher.hash("Passw0rd!")).willReturn("hash");
        given(users.save(any(User.class))).willAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.assignId(20L);
            return saved;
        });

        long id = service.createStaff(ADMIN, new CreateStaffCommand(
                "T2001", "王老师", "wang@campus.edu", "Passw0rd!", Role.TEACHER, "计算机学院"));

        assertThat(id).isEqualTo(20L);
        ArgumentCaptor<IntegrationEvent> captor = ArgumentCaptor.forClass(IntegrationEvent.class);
        then(events).should().publish(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(UserRegisteredEvent.class);
        then(audit).should().record(eq("STAFF_CREATED"), eq(1L), eq("USER"), eq("20"),
                eq("TEACHER ****"));
    }

    @Test
    void changeRoleAuditsOldAndNewRole() {
        User user = User.reconstitute(10L, "2023001217", "小明", "a@b.cn", "h",
                Role.STUDENT, com.campusoverflow.identity.domain.UserStatus.ACTIVE, false, null, null, NOW, 0);
        given(users.findById(10L)).willReturn(Optional.of(user));

        service.changeRole(ADMIN, 10L, Role.TA);

        assertThat(user.role()).isEqualTo(Role.TA);
        then(audit).should().record("ROLE_CHANGED", 1L, "USER", "10", "STUDENT -> TA");
    }

    @Test
    void disableMarksUserDisabledAndClearsSessions() {
        User user = User.reconstitute(10L, "2023001217", "小明", "a@b.cn", "h",
                Role.STUDENT, com.campusoverflow.identity.domain.UserStatus.ACTIVE, false, null, null, NOW, 0);
        given(users.findById(10L)).willReturn(Optional.of(user));
        given(sessions.invalidateAll("2023001217")).willReturn(2);

        service.disable(ADMIN, 10L);

        assertThat(user.status()).isEqualTo(com.campusoverflow.identity.domain.UserStatus.DISABLED);
        then(users).should().save(user);
        then(sessions).should().invalidateAll("2023001217");
        then(audit).should().record("USER_DISABLED", 1L, "USER", "10", "sessions=2");
    }

    @Test
    void disableRequiresAdminBeforeLoadingUser() {
        assertThatThrownBy(() -> service.disable(new Actor(2, "alice", Role.STUDENT), 10L))
                .isInstanceOf(ForbiddenException.class)
                .hasFieldOrPropertyWithValue("code", "ID-3001");
    }

    @Test
    void missingUserThrowsNotFound() {
        given(users.findById(99L)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.verify(ADMIN, 99L))
                .isInstanceOf(NotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "ID-4001");
    }
}
