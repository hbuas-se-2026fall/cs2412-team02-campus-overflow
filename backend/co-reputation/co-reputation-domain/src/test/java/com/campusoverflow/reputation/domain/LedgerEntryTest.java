package com.campusoverflow.reputation.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class LedgerEntryTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    @Test
    void ofCreatesEntryWithoutId() {
        LedgerEntry entry = LedgerEntry.of(7L, "e-1", ReputationReason.ANSWER_ACCEPTED, 15, "ANSWER", 42L, NOW);

        assertThat(entry.id()).isNull();
        assertThat(entry.userId()).isEqualTo(7L);
        assertThat(entry.eventId()).isEqualTo("e-1");
        assertThat(entry.reason()).isEqualTo(ReputationReason.ANSWER_ACCEPTED);
        assertThat(entry.delta()).isEqualTo(15);
        assertThat(entry.refType()).isEqualTo("ANSWER");
        assertThat(entry.refId()).isEqualTo(42L);
        assertThat(entry.createdAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsNullEventId() {
        assertThatThrownBy(() -> LedgerEntry.of(7L, null, ReputationReason.ANSWER_VOTE, 10, "VOTE", 1L, NOW))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsNullReason() {
        assertThatThrownBy(() -> LedgerEntry.of(7L, "e-2", null, 10, "VOTE", 1L, NOW))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void reasonLabelsAreHumanReadable() {
        assertThat(ReputationReason.ANSWER_ACCEPTED.label()).isEqualTo("回答被采纳");
        assertThat(ReputationReason.BOUNTY_AWARDED.label()).isEqualTo("赢得悬赏");
    }

    @Test
    void onlyVoteReasonsCountAsVotes() {
        assertThat(ReputationReason.QUESTION_VOTE.isVote()).isTrue();
        assertThat(ReputationReason.ANSWER_VOTE.isVote()).isTrue();
        assertThat(ReputationReason.ANSWER_ACCEPTED.isVote()).isFalse();
        assertThat(ReputationReason.BOUNTY_AWARDED.isVote()).isFalse();
    }
}
