package com.campusoverflow.shared.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventIdsTest {

    @Test
    void nextReturnsUniqueUuid() {
        String first = EventIds.next();
        String second = EventIds.next();
        assertThat(UUID.fromString(first)).isNotNull();
        assertThat(second).isNotEqualTo(first);
    }
}
