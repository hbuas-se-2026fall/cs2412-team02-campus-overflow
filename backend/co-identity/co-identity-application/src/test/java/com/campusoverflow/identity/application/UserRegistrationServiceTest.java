package com.campusoverflow.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.campusoverflow.identity.api.event.UserRegisteredEvent;
import com.campusoverflow.identity.domain.PasswordHasher;
import com.campusoverflow.identity.domain.User;
import com.campusoverflow.identity.domain.UserRepository;
import com.campusoverflow.shared.audit.AuditTrail;
import com.campusoverflow.shared.domain.BusinessRuleException;
import com.campusoverflow.shared.domain.ConflictException;
import com.campusoverflow.shared.event.IntegrationEvent;
import com.campusoverflow.shared.event.IntegrationEventPublisher;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserRegistrationServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private PasswordHasher hasher;
    @Mock
    private IntegrationEventPublisher events;
    @Mock
    private AuditTrail audit;

    private final Clock clock = Clock.fixed(Instant.parse("2026-09-01T08:00:00Z"), ZoneOffset.UTC);
    private UserRegistrationService service;

    @BeforeEach
    void setUp() {
        service = new UserRegistrationService(users, hasher, events, audit, clock);
    }

    private RegisterUserCommand command() {
        return new RegisterUserCommand("2023001217", "小明", "Ming@Campus.edu", "Passw0rd!", null, null);
    }

    @Test
    void registerPublishesEventAndMasksAuditDetail() {
        given(hasher.hash("Passw0rd!")).willReturn("hash");
        given(users.save(any(User.class))).willAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.assignId(7L);
            return saved;
        });

        long id = service.register(command());

        assertThat(id).isEqualTo(7L);
        ArgumentCaptor<IntegrationEvent> captor = ArgumentCaptor.forClass(IntegrationEvent.class);
        then(events).should().publish(captor.capture());
        assertThat(captor.getValue()).isInstanceOfSatisfying(UserRegisteredEvent.class, event -> {
            assertThat(event.userId()).isEqualTo(7L);
            assertThat(event.displayName()).isEqualTo("小明");
            assertThat(event.role()).isEqualTo(Role.STUDENT);
            assertThat(event.eventId()).isNotBlank();
        });
        then(audit).should().record(eq("USER_REGISTERED"), eq(7L), eq("USER"), eq("7"), eq("2023****17"));
    }

    @Test
    void duplicateUsernameIsRejectedBeforeSave() {
        given(hasher.hash("Passw0rd!")).willReturn("hash");
        given(users.existsByUsername("2023001217")).willReturn(true);

        assertThatThrownBy(() -> service.register(command()))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "ID-2001");
        then(users).should(never()).save(any());
        then(events).shouldHaveNoInteractions();
        then(audit).shouldHaveNoInteractions();
    }

    @Test
    void duplicateDisplayNameIsRejected() {
        given(hasher.hash("Passw0rd!")).willReturn("hash");
        given(users.existsByDisplayName("小明")).willReturn(true);

        assertThatThrownBy(() -> service.register(command()))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "ID-2002");
        then(users).should(never()).save(any());
    }

    @Test
    void duplicateEmailIsRejected() {
        given(hasher.hash("Passw0rd!")).willReturn("hash");
        given(users.existsByEmail("ming@campus.edu")).willReturn(true);

        assertThatThrownBy(() -> service.register(command()))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "ID-2003");
        then(users).should(never()).save(any());
    }

    @Test
    void invalidPasswordStopsBeforeHashing() {
        RegisterUserCommand bad = new RegisterUserCommand(
                "2023001217", "小明", "a@b.cn", "weak", null, null);
        assertThatThrownBy(() -> service.register(bad))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "ID-1004");
        then(hasher).shouldHaveNoInteractions();
        then(users).shouldHaveNoInteractions();
        then(events).shouldHaveNoInteractions();
    }
}
