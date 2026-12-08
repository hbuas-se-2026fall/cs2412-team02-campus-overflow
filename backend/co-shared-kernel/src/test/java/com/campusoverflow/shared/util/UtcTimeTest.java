package com.campusoverflow.shared.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;

class UtcTimeTest {

    private static final Instant INSTANT = Instant.parse("2026-09-01T08:00:00Z");

    @Test
    void nullValuesPassThrough() {
        assertThat(UtcTime.toDb(null)).isNull();
        assertThat(UtcTime.fromDb(null)).isNull();
    }

    @Test
    void roundTripKeepsInstant() {
        assertThat(UtcTime.fromDb(UtcTime.toDb(INSTANT))).isEqualTo(INSTANT);
    }

    @Test
    void conversionIsIndependentOfDefaultTimeZone() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            assertThat(UtcTime.toDb(INSTANT)).isEqualTo(LocalDateTime.parse("2026-09-01T08:00:00"));
        } finally {
            TimeZone.setDefault(original);
        }
    }
}
