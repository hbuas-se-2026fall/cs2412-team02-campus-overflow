package com.campusoverflow.reputation.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import com.campusoverflow.shared.domain.ConflictException;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;

class BountyLifecycleTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");
    private static final Actor TEACHER = new Actor(9, "王老师", Role.TEACHER);
    private static final Actor STUDENT = new Actor(3, "小明", Role.STUDENT);

    private static Bounty opened() {
        return Bounty.open(100L, true, TEACHER, true, 50, 3, NOW);
    }

    @Test
    void onlyCourseManagersMaySponsor() {
        assertThatThrownBy(() -> Bounty.open(100L, true, STUDENT, false, 50, 3, NOW))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void closedQuestionCannotBeSponsored() {
        assertThatThrownBy(() -> Bounty.open(100L, false, TEACHER, true, 50, 3, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void pointsMustStayWithinBounds() {
        assertThatThrownBy(() -> Bounty.open(100L, true, TEACHER, true, Bounty.MIN_POINTS - 1, 3, NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Bounty.open(100L, true, TEACHER, true, Bounty.MAX_POINTS + 1, 3, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void durationMustStayWithinBounds() {
        assertThatThrownBy(() -> Bounty.open(100L, true, TEACHER, true, 50, 0, NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Bounty.open(100L, true, TEACHER, true, 50, Bounty.MAX_DAYS + 1, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void openingComputesExpiryFromDays() {
        Bounty bounty = opened();

        assertThat(bounty.status()).isEqualTo(BountyStatus.OPEN);
        assertThat(bounty.sponsorId()).isEqualTo(9L);
        assertThat(bounty.expiresAt()).isEqualTo(NOW.plus(3, ChronoUnit.DAYS));
        assertThat(bounty.winnerId()).isNull();
        assertThat(bounty.closedAt()).isNull();
    }

    @Test
    void awardRecordsWinnerAndClosesBounty() {
        Bounty bounty = opened();
        Instant closedAt = NOW.plus(1, ChronoUnit.DAYS);

        bounty.award(500L, 3L, closedAt);

        assertThat(bounty.status()).isEqualTo(BountyStatus.AWARDED);
        assertThat(bounty.answerId()).isEqualTo(500L);
        assertThat(bounty.winnerId()).isEqualTo(3L);
        assertThat(bounty.closedAt()).isEqualTo(closedAt);
    }

    @Test
    void sponsorCannotAwardBountyToSelf() {
        Bounty bounty = opened();

        assertThatThrownBy(() -> bounty.award(500L, 9L, NOW)).isInstanceOf(BusinessRuleException.class);
        assertThat(bounty.status()).isEqualTo(BountyStatus.OPEN);
    }

    @Test
    void closeMarksExpired() {
        Bounty bounty = opened();

        bounty.close(NOW.plus(4, ChronoUnit.DAYS));

        assertThat(bounty.status()).isEqualTo(BountyStatus.EXPIRED);
        assertThat(bounty.winnerId()).isNull();
    }

    @Test
    void settledBountyCannotBeSettledTwice() {
        Bounty bounty = opened();
        bounty.award(500L, 3L, NOW);

        assertThatThrownBy(() -> bounty.award(501L, 4L, NOW)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> bounty.close(NOW)).isInstanceOf(ConflictException.class);
    }

    @Test
    void isDueOnlyWhenOpenAndPastExpiry() {
        Bounty bounty = opened();

        assertThat(bounty.isDue(NOW)).isFalse();
        assertThat(bounty.isDue(bounty.expiresAt())).isTrue();

        bounty.award(500L, 3L, NOW);
        assertThat(bounty.isDue(bounty.expiresAt().plusSeconds(1))).isFalse();
    }

    @Test
    void idCanBeAssignedOnlyOnce() {
        Bounty bounty = opened();
        bounty.assignId(77L);

        assertThat(bounty.id()).isEqualTo(77L);
        assertThatThrownBy(() -> bounty.assignId(78L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void reconstituteKeepsPersistedState() {
        Bounty bounty = Bounty.reconstitute(5L, 100L, 9L, 20, BountyStatus.EXPIRED, NOW,
                NOW.plus(2, ChronoUnit.DAYS), null, null, NOW.plus(3, ChronoUnit.DAYS));

        assertThat(bounty.id()).isEqualTo(5L);
        assertThat(bounty.points()).isEqualTo(20);
        assertThat(bounty.status()).isEqualTo(BountyStatus.EXPIRED);
    }
}
