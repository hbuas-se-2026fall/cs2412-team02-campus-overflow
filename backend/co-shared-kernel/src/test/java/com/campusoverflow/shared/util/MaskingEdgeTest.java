package com.campusoverflow.shared.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MaskingEdgeTest {

    @Test
    void accountHandlesNullAndShortValues() {
        assertThat(Masking.account(null)).isEqualTo("****");
        assertThat(Masking.account("")).isEqualTo("****");
        assertThat(Masking.account("123456")).isEqualTo("****");
    }

    @Test
    void accountKeepsPrefixAndSuffixForLongerValues() {
        assertThat(Masking.account("1234567")).isEqualTo("1234****67");
        assertThat(Masking.account("2023001217")).isEqualTo("2023****17");
    }

    @Test
    void emailHandlesMissingAtSign() {
        assertThat(Masking.email(null)).isEqualTo("***");
        assertThat(Masking.email("alice")).isEqualTo("***");
        assertThat(Masking.email("a@b.cn")).isEqualTo("a***@b.cn");
    }
}
