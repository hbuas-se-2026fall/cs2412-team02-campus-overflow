package com.campusoverflow.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class GuardTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void requireTextRejectsBlank(String value) {
        assertThatThrownBy(() -> Guard.requireText(value, 2, 20, "X-1001", "昵称"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "X-1001")
                .hasMessageContaining("昵称不能为空");
    }

    @Test
    void requireTextRejectsOutOfRangeLength() {
        assertThatThrownBy(() -> Guard.requireText("a", 2, 5, "X-1002", "昵称"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("2–5");
        assertThatThrownBy(() -> Guard.requireText("abcdef", 2, 5, "X-1002", "昵称"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void requireTextTrimsAndCountsCodePoints() {
        assertThat(Guard.requireText("  小明  ", 2, 2, "X-1", "昵称")).isEqualTo("小明");
        assertThat(Guard.requireText("😀A", 2, 2, "X-1", "昵称")).isEqualTo("😀A");
    }

    @Test
    void requireNonNullReturnsValueOrThrows() {
        Object value = new Object();
        assertThat(Guard.requireNonNull(value, "X-2", "用户")).isSameAs(value);
        assertThatThrownBy(() -> Guard.requireNonNull(null, "X-2", "用户"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "X-2")
                .hasMessageContaining("用户不能为空");
    }
}
