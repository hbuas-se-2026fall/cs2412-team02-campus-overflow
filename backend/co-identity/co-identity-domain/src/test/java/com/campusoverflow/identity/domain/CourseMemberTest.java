package com.campusoverflow.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CourseMemberTest {

    private static final Instant NOW = Instant.parse("2026-09-01T08:00:00Z");

    @Test
    void courseTeacherRoleCannotBeDowngraded() {
        CourseMember teacher = CourseMember.teacher(1, 5, NOW);
        assertThatThrownBy(() -> teacher.changeRole(CourseRole.STUDENT))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "ID-1013");
        teacher.changeRole(CourseRole.TEACHER);
        assertThat(teacher.role()).isEqualTo(CourseRole.TEACHER);
    }

    @Test
    void studentCanBePromotedToAssistant() {
        CourseMember student = CourseMember.student(1, 6, NOW);
        assertThat(student.role().canManage()).isFalse();
        student.changeRole(CourseRole.TA);
        assertThat(student.role().canManage()).isTrue();
        assertThatThrownBy(() -> student.changeRole(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void reconstituteKeepsStoredState() {
        CourseMember member = CourseMember.reconstitute(2, 7, CourseRole.STUDENT, NOW);
        assertThat(member.courseId()).isEqualTo(2L);
        assertThat(member.userId()).isEqualTo(7L);
        assertThat(member.role()).isEqualTo(CourseRole.STUDENT);
        assertThat(member.joinedAt()).isEqualTo(NOW);
    }
}
