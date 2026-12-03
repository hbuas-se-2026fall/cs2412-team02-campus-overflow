package com.campusoverflow.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DomainExceptionTest {

    @Test
    void businessRuleCarriesCodeAndStatus() {
        BusinessRuleException e = new BusinessRuleException("ID-1004", "密码不合法");
        assertThat(e.code()).isEqualTo("ID-1004");
        assertThat(e.getMessage()).isEqualTo("密码不合法");
        assertThat(e.suggestedStatus()).isEqualTo(422);
        assertThat(e).isInstanceOf(DomainException.class);
    }

    @Test
    void conflictCarriesCodeAndStatus() {
        ConflictException e = new ConflictException("ID-2001", "重复注册");
        assertThat(e.code()).isEqualTo("ID-2001");
        assertThat(e.suggestedStatus()).isEqualTo(409);
    }

    @Test
    void forbiddenCarriesCodeAndStatus() {
        ForbiddenException e = new ForbiddenException("ID-3001", "无权限");
        assertThat(e.code()).isEqualTo("ID-3001");
        assertThat(e.suggestedStatus()).isEqualTo(403);
    }

    @Test
    void notFoundCarriesCodeAndStatus() {
        NotFoundException e = new NotFoundException("ID-4001", "不存在");
        assertThat(e.code()).isEqualTo("ID-4001");
        assertThat(e.suggestedStatus()).isEqualTo(404);
    }
}
