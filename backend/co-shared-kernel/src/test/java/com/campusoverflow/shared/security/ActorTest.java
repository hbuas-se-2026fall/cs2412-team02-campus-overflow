package com.campusoverflow.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ActorTest {

    @Test
    void adminHasAllPrivileges() {
        Actor admin = new Actor(1, "admin", Role.ADMIN);
        assertThat(admin.isAdmin()).isTrue();
        assertThat(admin.isTeacherOrAdmin()).isTrue();
        assertThat(admin.is(1)).isTrue();
        assertThat(admin.is(2)).isFalse();
    }

    @Test
    void teacherAndAssistantCanManageButStudentCannot() {
        assertThat(new Actor(2, "t", Role.TEACHER).isTeacherOrAdmin()).isTrue();
        assertThat(new Actor(3, "ta", Role.TA).isTeacherOrAdmin()).isFalse();
        assertThat(new Actor(4, "s", Role.STUDENT).isTeacherOrAdmin()).isFalse();
        assertThat(new Actor(4, "s", Role.STUDENT).isAdmin()).isFalse();
    }

    @Test
    void roleHasChineseLabel() {
        assertThat(Role.STUDENT.label()).isEqualTo("学生");
        assertThat(Role.ADMIN.label()).isEqualTo("管理员");
    }
}
