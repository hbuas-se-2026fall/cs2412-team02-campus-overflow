package com.campusoverflow.discovery.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.discovery.domain.notification.Notification;
import com.campusoverflow.discovery.domain.notification.NotificationRepository;
import com.campusoverflow.discovery.domain.notification.NotificationType;
import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.identity.api.UserSummary;
import com.campusoverflow.qa.api.event.AnswerAcceptedEvent;
import com.campusoverflow.qa.api.event.AnswerSubmittedEvent;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationProjectorTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    @Mock
    private NotificationRepository notifications;
    @Mock
    private IdentityApi identity;

    private NotificationProjector projector;

    @BeforeEach
    void setUp() {
        projector = new NotificationProjector(notifications, identity);
    }

    @Test
    void acceptedAnswerNotifiesAnswerAuthor() {
        when(notifications.exists("evt-1", 3L)).thenReturn(false);

        projector.on(new AnswerAcceptedEvent("evt-1", NOW, 11L, 22L, 3L, 2L, 2L, "跳表问题"));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(captor.capture());
        assertThat(captor.getValue().recipientId()).isEqualTo(3L);
        assertThat(captor.getValue().type()).isEqualTo(NotificationType.ANSWER_ACCEPTED);
        assertThat(captor.getValue().title()).contains("跳表问题");
    }

    @Test
    void replayedEventDoesNotCreateDuplicateNotification() {
        when(notifications.exists("evt-1", 3L)).thenReturn(true);

        projector.on(new AnswerAcceptedEvent("evt-1", NOW, 11L, 22L, 3L, 2L, 2L, "跳表问题"));

        verify(notifications, never()).save(any());
    }

    @Test
    void selfAnsweredQuestionDoesNotNotifyAuthor() {
        projector.on(new AnswerSubmittedEvent("evt-2", NOW, 11L, 22L, 3L, 3L, "自己的问题"));

        verify(notifications, never()).exists(anyString(), anyLong());
        verify(notifications, never()).save(any());
    }
}