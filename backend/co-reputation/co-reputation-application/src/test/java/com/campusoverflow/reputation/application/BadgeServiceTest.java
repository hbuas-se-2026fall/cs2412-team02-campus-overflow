package com.campusoverflow.reputation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.reputation.api.event.BadgeAwardedEvent;
import com.campusoverflow.reputation.domain.BadgeAward;
import com.campusoverflow.reputation.domain.BadgeRepository;
import com.campusoverflow.reputation.domain.BadgeType;
import com.campusoverflow.shared.event.IntegrationEventPublisher;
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
class BadgeServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    @Mock
    private BadgeRepository badges;
    @Mock
    private IntegrationEventPublisher events;

    private BadgeService service;

    @BeforeEach
    void setUp() {
        service = new BadgeService(badges, events, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void awardsBadgeAndPublishesEventOnFirstGrant() {
        when(badges.has(7L, BadgeType.FIRST_ANSWER)).thenReturn(false);

        service.grant(7L, BadgeType.FIRST_ANSWER);

        ArgumentCaptor<BadgeAward> award = ArgumentCaptor.forClass(BadgeAward.class);
        verify(badges).award(award.capture());
        assertThat(award.getValue().userId()).isEqualTo(7L);
        assertThat(award.getValue().type()).isEqualTo(BadgeType.FIRST_ANSWER);
        assertThat(award.getValue().awardedAt()).isEqualTo(NOW);

        ArgumentCaptor<BadgeAwardedEvent> event = ArgumentCaptor.forClass(BadgeAwardedEvent.class);
        verify(events).publish(event.capture());
        assertThat(event.getValue().userId()).isEqualTo(7L);
        assertThat(event.getValue().badgeCode()).isEqualTo("FIRST_ANSWER");
        assertThat(event.getValue().badgeName()).isEqualTo("初来乍到");
        assertThat(event.getValue().occurredAt()).isEqualTo(NOW);
        assertThat(event.getValue().eventId()).isNotBlank();
    }

    @Test
    void skipsSilentlyWhenBadgeAlreadyOwned() {
        when(badges.has(7L, BadgeType.TEACHER_ENDORSED)).thenReturn(true);

        service.grant(7L, BadgeType.TEACHER_ENDORSED);

        verify(badges, never()).award(any());
        verify(events, never()).publish(any());
    }

    @Test
    void grantsReputationMilestoneBadgeWithDisplayName() {
        when(badges.has(9L, BadgeType.REPUTATION_1000)).thenReturn(false);

        service.grant(9L, BadgeType.REPUTATION_1000);

        ArgumentCaptor<BadgeAwardedEvent> event = ArgumentCaptor.forClass(BadgeAwardedEvent.class);
        verify(events).publish(event.capture());
        assertThat(event.getValue().badgeCode()).isEqualTo("REPUTATION_1000");
        assertThat(event.getValue().badgeName()).isEqualTo("德高望重");
    }
}
