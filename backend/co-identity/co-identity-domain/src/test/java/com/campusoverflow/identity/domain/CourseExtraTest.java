package com.campusoverflow.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusoverflow.shared.domain.BusinessRuleException;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CourseExtraTest {

    private static final Instant NOW = Instant.parse("2026-09-01T08:00:00Z");
    private final Actor teacher = new Actor(5, "王老师", Role.TEACHER);
    private final Actor admin = new Actor(6, "管理员", Role.ADMIN);

    @Test
    void onlyTeacherOrAdminCanCreateCourse() {
        assertThatThrownBy(() -> Course.create(null, "ds101", "数据结构", "2026-秋", NOW))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> Course.create(new Actor(2, "alice", Role.STUDENT), "ds101", "数据结构", "2026-秋", NOW))
                .isInstanceOf(ForbiddenException.class);
        assertThat(Course.create(admin, "ds-101", "数据结构", "2026-秋", NOW).code()).isEqualTo("DS-101");
    }

    @Test
    void validatesCodeNameAndTerm() {
        assertThatThrownBy(() -> Course.create(teacher, "a", "数据结构", "2026-秋", NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("课程代码");
        assertThatThrownBy(() -> Course.create(teacher, "ds_101", "数据结构", "2026-秋", NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Course.create(teacher, "ds101", "数", "2026-秋", NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Course.create(teacher, "ds101", "数据结构", "2", NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void assignIdAndReconstitute() {
        Course c = Course.create(teacher, "ds101", "数据结构", "2026-秋", NOW);
        assertThat(c.id()).isNull();
        c.assignId(11);
        assertThat(c.id()).isEqualTo(11L);
        assertThatThrownBy(() -> c.assignId(12)).isInstanceOf(IllegalStateException.class);

        Course r = Course.reconstitute(9L, "DS101", "数据结构", "2026-秋", 5L, NOW);
        assertThat(r.teacherId()).isEqualTo(5L);
        assertThat(r.createdAt()).isEqualTo(NOW);
    }
}
