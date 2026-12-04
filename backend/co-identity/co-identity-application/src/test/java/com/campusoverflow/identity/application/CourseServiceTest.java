package com.campusoverflow.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.campusoverflow.identity.domain.Course;
import com.campusoverflow.identity.domain.CourseMember;
import com.campusoverflow.identity.domain.CourseRepository;
import com.campusoverflow.identity.domain.CourseRole;
import com.campusoverflow.identity.domain.User;
import com.campusoverflow.identity.domain.UserRepository;
import com.campusoverflow.identity.domain.UserStatus;
import com.campusoverflow.shared.domain.ConflictException;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-01T08:00:00Z");

    @Mock
    private CourseRepository courses;
    @Mock
    private UserRepository users;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private CourseService service;

    @BeforeEach
    void setUp() {
        service = new CourseService(courses, users, clock);
    }

    @Test
    void createSavesCourseAndTeacherMembership() {
        Actor teacher = new Actor(5, "王老师", Role.TEACHER);
        given(courses.save(any(Course.class))).willAnswer(invocation -> {
            Course saved = invocation.getArgument(0);
            saved.assignId(11L);
            return saved;
        });

        long id = service.create(teacher, new CreateCourseCommand("ds101", "数据结构", "2026-秋"));

        assertThat(id).isEqualTo(11L);
        then(courses).should().saveMember(argThat(member ->
                member.courseId() == 11L && member.userId() == 5L && member.role() == CourseRole.TEACHER));
    }

    @Test
    void createRejectsDuplicateCodeInSameTerm() {
        given(courses.existsByCodeAndTerm("DS101", "2026-秋")).willReturn(true);
        assertThatThrownBy(() -> service.create(
                new Actor(5, "王老师", Role.TEACHER),
                new CreateCourseCommand("ds101", "数据结构", "2026-秋")))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "ID-2004");
    }

    @Test
    void joinSavesStudentMembership() {
        Actor student = new Actor(6, "小明", Role.STUDENT);
        given(courses.findById(11L)).willReturn(Optional.of(
                Course.reconstitute(11L, "DS101", "数据结构", "2026-秋", 5L, NOW)));

        service.join(student, 11L);

        then(courses).should().saveMember(argThat(member ->
                member.courseId() == 11L && member.userId() == 6L && member.role() == CourseRole.STUDENT));
    }

    @Test
    void joinRejectsExistingMembership() {
        Actor student = new Actor(6, "小明", Role.STUDENT);
        given(courses.findById(11L)).willReturn(Optional.of(
                Course.reconstitute(11L, "DS101", "数据结构", "2026-秋", 5L, NOW)));
        given(courses.findMember(11L, 6L)).willReturn(Optional.of(CourseMember.student(11L, 6L, NOW)));

        assertThatThrownBy(() -> service.join(student, 11L))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "ID-2005");
    }

    @Test
    void assignRoleRequiresCourseTeacherOrAdmin() {
        Course course = Course.reconstitute(11L, "DS101", "数据结构", "2026-秋", 5L, NOW);
        given(courses.findById(11L)).willReturn(Optional.of(course));

        assertThatThrownBy(() -> service.assignRole(
                new Actor(6, "小明", Role.STUDENT), 11L, 7L, CourseRole.TA))
                .isInstanceOf(ForbiddenException.class)
                .hasFieldOrPropertyWithValue("code", "ID-3003");

        given(courses.findMember(11L, 7L)).willReturn(Optional.of(CourseMember.student(11L, 7L, NOW)));
        service.assignRole(new Actor(6, "管理员", Role.ADMIN), 11L, 7L, CourseRole.TA);
        then(courses).should().saveMember(argThat(member -> member.role() == CourseRole.TA));
    }

    @Test
    void membersUsesFallbackNameForUnknownUser() {
        given(courses.findById(11L)).willReturn(Optional.of(
                Course.reconstitute(11L, "DS101", "数据结构", "2026-秋", 5L, NOW)));
        given(courses.findMembers(11L)).willReturn(List.of(CourseMember.student(11L, 6L, NOW)));
        given(users.findAllById(List.of(6L))).willReturn(List.of());

        assertThat(service.members(11L).get(0).displayName()).isEqualTo("未知用户");
    }

    @Test
    void listAllIncludesMembershipRoleWhenLoggedIn() {
        Course course = Course.reconstitute(11L, "DS101", "数据结构", "2026-秋", 5L, NOW);
        given(courses.findAll()).willReturn(List.of(course));
        given(courses.findMembershipsOfUser(6L)).willReturn(List.of(CourseMember.student(11L, 6L, NOW)));
        given(users.findAllById(List.of(5L))).willReturn(List.of(
                User.reconstitute(5L, "T2001", "王老师", "t@b.cn", "h", Role.TEACHER,
                        UserStatus.ACTIVE, true, null, null, NOW, 0)));

        var views = service.listAll(new Actor(6, "小明", Role.STUDENT));

        assertThat(views.get(0).myRole()).isEqualTo("STUDENT");
    }

    @Test
    void myCoursesOnlyReturnsJoinedCourses() {
        Course joined = Course.reconstitute(11L, "DS101", "数据结构", "2026-秋", 5L, NOW);
        Course other = Course.reconstitute(12L, "DS102", "算法", "2026-秋", 6L, NOW);
        given(courses.findAll()).willReturn(List.of(joined, other));
        given(courses.findMembershipsOfUser(7L)).willReturn(List.of(CourseMember.student(11L, 7L, NOW)));
        given(users.findAllById(List.of(5L))).willReturn(List.of(
                User.reconstitute(5L, "T2001", "王老师", "t@b.cn", "h", Role.TEACHER,
                        UserStatus.ACTIVE, true, null, null, NOW, 0)));

        assertThat(service.myCourses(7L)).hasSize(1);
    }
}
