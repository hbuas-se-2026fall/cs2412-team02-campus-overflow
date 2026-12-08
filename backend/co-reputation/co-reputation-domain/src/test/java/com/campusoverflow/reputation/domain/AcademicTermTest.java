package com.campusoverflow.reputation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class AcademicTermTest {

    @Test
    void springTermCoversFebruaryToJuly() {
        assertThat(AcademicTerm.termKey(Instant.parse("2026-03-15T04:00:00Z"))).isEqualTo("2026-SPRING");
        assertThat(AcademicTerm.termKey(Instant.parse("2026-07-01T02:00:00Z"))).isEqualTo("2026-SPRING");
    }

    @Test
    void fallTermCoversAugustToDecember() {
        assertThat(AcademicTerm.termKey(Instant.parse("2026-08-01T02:00:00Z"))).isEqualTo("2026-FALL");
        assertThat(AcademicTerm.termKey(Instant.parse("2026-12-31T02:00:00Z"))).isEqualTo("2026-FALL");
    }

    @Test
    void januaryBelongsToPreviousYearFallTerm() {
        assertThat(AcademicTerm.termKey(Instant.parse("2027-01-15T02:00:00Z"))).isEqualTo("2026-FALL");
    }

    @Test
    void weekKeyUsesIsoWeekBasedYear() {
        assertThat(AcademicTerm.weekKey(Instant.parse("2026-10-08T02:00:00Z"))).isEqualTo("2026-W41");
        assertThat(AcademicTerm.weekKey(Instant.parse("2027-01-01T04:00:00Z"))).isEqualTo("2026-W53");
    }

    @Test
    void monthKeyIsZeroPadded() {
        assertThat(AcademicTerm.monthKey(Instant.parse("2026-10-08T02:00:00Z"))).isEqualTo("2026-10");
        assertThat(AcademicTerm.monthKey(Instant.parse("2026-03-15T04:00:00Z"))).isEqualTo("2026-03");
    }

    @Test
    void campusZoneIsShanghai() {
        assertThat(AcademicTerm.CAMPUS_ZONE.getId()).isEqualTo("Asia/Shanghai");
    }
}
