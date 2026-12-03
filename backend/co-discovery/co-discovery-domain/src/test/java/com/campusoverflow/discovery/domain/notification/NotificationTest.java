package com.campusoverflow.discovery.domain.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import com.campusoverflow.shared.domain.ForbiddenException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class NotificationTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    private static Notification created() {
        return Notification.create(7L, NotificationType.ANSWER_ACCEPTED, "  你的回答被采纳  ", "/questions/1",
                "e-1", NOW);
    }

    @Test
    void createRejectsNonPositiveRecipient() {
        assertThatThrownBy(() -> Notification.create(0L, NotificationType.MENTIONED, "标题", "/x", "e-1", NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createRejectsBlankTitle() {
        assertThatThrownBy(() -> Notification.create(7L, NotificationType.MENTIONED, "   ", "/x", "e-1", NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createTrimsTitleAndStartsUnread() {
        Notification notification = created();

        assertThat(notification.id()).isNull();
        assertThat(notification.title()).isEqualTo("你的回答被采纳");
        assertThat(notification.recipientId()).isEqualTo(7L);
        assertThat(notification.type()).isEqualTo(NotificationType.ANSWER_ACCEPTED);
        assertThat(notification.sourceEventId()).isEqualTo("e-1");
        assertThat(notification.read()).isFalse();
        assertThat(notification.createdAt()).isEqualTo(NOW);
    }

    @Test
    void ownerMarksNotificationRead() {
        Notification notification = created();

        notification.markRead(7L);

        assertThat(notification.read()).isTrue();
    }

    @Test
    void otherUserCannotMarkNotificationRead() {
        Notification notification = created();

        assertThatThrownBy(() -> notification.markRead(8L)).isInstanceOf(ForbiddenException.class);
        assertThat(notification.read()).isFalse();
    }

    @Test
    void assignIdAndReconstitute() {
        Notification notification = created();
        notification.assignId(42L);
        assertThat(notification.id()).isEqualTo(42L);

        Notification restored = Notification.reconstitute(42L, 7L, NotificationType.BADGE_AWARDED, "获得徽章",
                "/profile", "e-9", true, NOW);
        assertThat(restored.id()).isEqualTo(42L);
        assertThat(restored.read()).isTrue();
        assertThat(restored.type()).isEqualTo(NotificationType.BADGE_AWARDED);
        assertThat(restored.link()).isEqualTo("/profile");
    }
}
