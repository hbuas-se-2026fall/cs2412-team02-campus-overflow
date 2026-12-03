package com.campusoverflow.qa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class VoteBoundaryTest {

    private static final Instant NOW = Instant.parse("2026-10-01T08:00:00Z");

    @Test
    void onlyPlusOrMinusOneIsAccepted() {
        assertThatThrownBy(() -> Vote.cast(1, 3, TargetType.QUESTION, 10, 0, NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-3002"));
        assertThatThrownBy(() -> Vote.cast(1, 3, TargetType.QUESTION, 10, -2, NOW))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("QA-3002"));
    }

    @Test
    void changeReturnsPreviousValueAndUpdatesTimestamp() {
        Vote v = Vote.cast(1, 3, TargetType.ANSWER, 50, 1, NOW);
        assertThat(v.change(-1, NOW.plusSeconds(10))).isEqualTo(1);
        assertThat(v.value()).isEqualTo(-1);
        assertThat(v.updatedAt()).isEqualTo(NOW.plusSeconds(10));
        assertThat(v.change(-1, NOW.plusSeconds(20))).isEqualTo(-1);
    }

    @Test
    void reconstituteKeepsAllFields() {
        Vote v = Vote.reconstitute(8L, 1, TargetType.QUESTION, 10, -1, NOW);
        assertThat(v.id()).isEqualTo(8L);
        assertThat(v.voterId()).isEqualTo(1L);
        assertThat(v.targetType()).isEqualTo(TargetType.QUESTION);
        assertThat(v.targetId()).isEqualTo(10L);
        assertThat(v.value()).isEqualTo(-1);
        assertThat(v.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void assignIdStoresId() {
        Vote v = Vote.cast(1, 3, TargetType.ANSWER, 50, 1, NOW);
        assertThat(v.id()).isNull();
        v.assignId(12);
        assertThat(v.id()).isEqualTo(12L);
    }
}
