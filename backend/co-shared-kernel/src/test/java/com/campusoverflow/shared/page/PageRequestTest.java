package com.campusoverflow.shared.page;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PageRequestTest {

    @Test
    void clampsPageAndSizeToLegalRange() {
        assertThat(new PageRequest(0, 10).page()).isEqualTo(1);
        assertThat(new PageRequest(-3, 10).page()).isEqualTo(1);
        assertThat(new PageRequest(2, 0).size()).isEqualTo(1);
        assertThat(new PageRequest(2, -5).size()).isEqualTo(1);
        assertThat(new PageRequest(2, 999).size()).isEqualTo(PageRequest.MAX_SIZE);
    }

    @Test
    void offsetIsBasedOnClampedValues() {
        assertThat(new PageRequest(1, 10).offset()).isZero();
        assertThat(new PageRequest(3, 10).offset()).isEqualTo(20);
        assertThat(new PageRequest(0, 999).offset()).isZero();
    }
}
