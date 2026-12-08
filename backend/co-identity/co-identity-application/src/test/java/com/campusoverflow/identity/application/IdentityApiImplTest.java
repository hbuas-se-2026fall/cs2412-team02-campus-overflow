package com.campusoverflow.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.campusoverflow.identity.api.CourseSummary;
import com.campusoverflow.identity.api.UserSummary;
import com.campusoverflow.identity.domain.Course;
import com.campusoverflow.identity.domain.CourseMember;
import com.campusoverflow.identity.domain.CourseRepository;
import com.campusoverflow.identity.domain.User;
import com.campusoverflow.identity.domain.UserRepository;
import com.campusoverflow.identity.domain.UserStatus;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IdentityApiImplTest {

    private static final Instant NOW = Instant.parse("2026-09-01T08:00:00Z");

    @Mock
    private UserRepository users;
    @Mock
    private CourseRepository courses;

    private IdentityApiImpl api;

    @BeforeEach
    void setUp() {
        api = new IdentityApiImpl(users, courses);
    }

    private User user(long id, Role role) {
        return User.reconstitute(id, "2023001217", "小明", "a@b.cn", "hash", role,
                UserStatus.ACTIVE, true, "计算机学院", null, NOW, 0);
    }

    @Test
    void findUserMapsToPublicSummary() {
        given(users.findById(10L)).willReturn(Optional.of(user(10L, Role.STUDENT)));

        UserSummary summary = api.findUser(10L).orElseThrow();

        assertThat(summary.id()).isEqualTo(10L);
        assertThat(summary.displayName()).isEqualTo("小明");
        assertThat(summary.role()).isEqualTo(Role.STUDENT);
        assertThat(summary.verified()).isTrue();
    }

    @Test
    void findUsersHandlesEmptyInputAndDuplicates() {
        assertThat(api.findUsers(null)).isEmpty();
        assertThat(api.findUsers(List.of())).isEmpty();

        given(users.findAllById(List.of(10L))).willReturn(List.of(user(10L, Role.STUDENT)));
        assertThat(api.findUsers(List.of(10L, 10L))).hasSize(1);
    }

    @Test
    void findByDisplayNameMapsToSummary() {
        given(users.findByDisplayName("小明")).willReturn(Optional.of(user(10L, Role.STUDENT)));
        assertThat(api.findByDisplayName("小明").orElseThrow().id()).isEqualTo(10L);
    }

    @Test
    void findCourseMapsToSummary() {
        given(courses.findById(11L)).willReturn(Optional.of(
                Course.reconstitute(11L, "DS101", "数据结构", "2026-秋", 5L, NOW)));

        CourseSummary summary = api.findCourse(11L).orElseThrow();

        assertThat(summary.code()).isEqualTo("DS101");
        assertThat(summary.teacherId()).isEqualTo(5L);
    }

    @Test
    void canManageCourseChecksAdminTeacherAndMembership() {
        given(users.findById(1L)).willReturn(Optional.empty());
        assertThat(api.canManageCourse(1L, 11L)).isFalse();

        given(users.findById(2L)).willReturn(Optional.of(user(2L, Role.ADMIN)));
        assertThat(api.canManageCourse(2L, 11L)).isTrue();

        given(users.findById(3L)).willReturn(Optional.of(user(3L, Role.TEACHER)));
        assertThat(api.canManageCourse(3L, null)).isTrue();

        given(users.findById(4L)).willReturn(Optional.of(user(4L, Role.STUDENT)));
        given(courses.findMember(11L, 4L)).willReturn(Optional.of(CourseMember.student(11L, 4L, NOW)));
        given(courses.findMember(12L, 4L)).willReturn(Optional.of(CourseMember.teacher(12L, 4L, NOW)));
        assertThat(api.canManageCourse(4L, 11L)).isFalse();
        assertThat(api.canManageCourse(4L, 12L)).isTrue();
    }
}
