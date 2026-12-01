package com.campusoverflow.reputation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class BadgePolicyTest {

    @Test
    void noBadgeBeforeFirstAcceptedAnswer() {
        assertThat(BadgePolicy.forAcceptedCount(0)).isEmpty();
    }

    @Test
    void firstAcceptedAnswerGrantsFirstAcceptedBadge() {
        assertThat(BadgePolicy.forAcceptedCount(1)).containsExactly(BadgeType.FIRST_ACCEPTED);
        assertThat(BadgePolicy.forAcceptedCount(9)).containsExactly(BadgeType.FIRST_ACCEPTED);
    }

    @Test
    void tenAcceptedAnswersGrantHelperBadge() {
        Set<BadgeType> badges = BadgePolicy.forAcceptedCount(10);

        assertThat(badges).containsExactlyInAnyOrder(BadgeType.FIRST_ACCEPTED, BadgeType.HELPER_10);
    }

    @Test
    void reputationBadgesFollowThresholds() {
        assertThat(BadgePolicy.forReputation(99)).isEmpty();
        assertThat(BadgePolicy.forReputation(100)).containsExactly(BadgeType.REPUTATION_100);
        assertThat(BadgePolicy.forReputation(999)).containsExactly(BadgeType.REPUTATION_100);
        assertThat(BadgePolicy.forReputation(1000))
                .containsExactlyInAnyOrder(BadgeType.REPUTATION_100, BadgeType.REPUTATION_1000);
    }

    @Test
    void negativeInputsGrantNothing() {
        assertThat(BadgePolicy.forAcceptedCount(-1)).isEmpty();
        assertThat(BadgePolicy.forReputation(-50)).isEmpty();
    }
}
