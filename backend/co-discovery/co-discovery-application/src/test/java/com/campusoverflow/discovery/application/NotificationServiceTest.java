package com.campusoverflow.discovery.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.discovery.domain.notification.Notification;
import com.campusoverflow.discovery.domain.notification.NotificationRepository;
import com.campusoverflow.discovery.domain.notification.NotificationType;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.domain.NotFoundException;
import com.campusoverflow.shared.page.PageRequest;
import com.campusoverflow.shared.page.PageResult;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");
    private static final Actor OWNER = new Actor(7L, "小明", Role.STUDENT);
    private static final Actor OTHER = new Actor(8L, "小红", Role.STUDENT);

    @Mock
    private NotificationRepository notifications;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(notifications);
    }

    @Test
    void listMapsDomainToView() {
        Notification n = Notification.reconstitute(1L, 7L, NotificationType.ANSWER_ACCEPTED,
                "你的回答被采纳", "/questions/1", "evt-1", false, NOW);
        when(notifications.findByRecipient(7L, new PageRequest(1, 20)))
                .thenReturn(new PageResult<>(List.of(n), 1, 1, 20));

        PageResult<NotificationView> result = service.list(OWNER, new PageRequest(1, 20));

        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).type()).isEqualTo("ANSWER_ACCEPTED");
        assertThat(result.items().get(0).read()).isFalse();
    }

    @Test
    void unreadCountUsesCurrentUser() {
        when(notifications.countUnread(7L)).thenReturn(3L);

        assertThat(service.unreadCount(OWNER)).isEqualTo(3);
    }

    @Test
    void onlyRecipientCanMarkRead() {
        Notification n = Notification.reconstitute(1L, 7L, NotificationType.ANSWER_ACCEPTED,
                "你的回答被采纳", "/questions/1", "evt-1", false, NOW);
        when(notifications.findById(1L)).thenReturn(Optional.of(n));

        assertThatThrownBy(() -> service.markRead(OTHER, 1L)).isInstanceOf(ForbiddenException.class);
        verify(notifications, never()).save(any());
    }

    @Test
    void ownerMarkReadPersists() {
        Notification n = Notification.reconstitute(1L, 7L, NotificationType.ANSWER_ACCEPTED,
                "你的回答被采纳", "/questions/1", "evt-1", false, NOW);
        when(notifications.findById(1L)).thenReturn(Optional.of(n));
        when(notifications.save(n)).thenReturn(n);

        service.markRead(OWNER, 1L);

        assertThat(n.read()).isTrue();
        verify(notifications).save(n);
    }

    @Test
    void missingNotificationIsNotFound() {
        when(notifications.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markRead(OWNER, 99L)).isInstanceOf(NotFoundException.class);
    }
}