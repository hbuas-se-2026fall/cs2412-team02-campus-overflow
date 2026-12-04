package com.campusoverflow.identity.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

    @Test
    void rejectsNullAndOutOfRangeLength() {
        assertThatThrownBy(() -> PasswordPolicy.validate(null))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "ID-1004");
        assertThatThrownBy(() -> PasswordPolicy.validate("abc1237"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("8–64");
        assertThatThrownBy(() -> PasswordPolicy.validate("a1" + "b".repeat(63)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("8–64");
    }

    @Test
    void requiresBothLetterAndDigit() {
        assertThatThrownBy(() -> PasswordPolicy.validate("12345678"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("字母和数字");
        assertThatThrownBy(() -> PasswordPolicy.validate("abcdefgh"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("字母和数字");
    }

    @Test
    void acceptsBoundaryLengths() {
        assertThatCode(() -> {
            PasswordPolicy.validate("abc12345");
            PasswordPolicy.validate("a1" + "b".repeat(62));
        }).doesNotThrowAnyException();
    }
}
