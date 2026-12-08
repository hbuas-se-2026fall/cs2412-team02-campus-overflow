package com.campusoverflow.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.campusoverflow.identity.domain.User;
import com.campusoverflow.identity.domain.UserRepository;
import com.campusoverflow.identity.domain.UserStatus;
import com.campusoverflow.shared.domain.NotFoundException;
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
class UserQueryServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private CourseService courseService;

    private UserQueryService service;

    @BeforeEach
    void setUp() {
        service = new UserQueryService(users, courseService);
    }

    @Test
    void meReturnsProfileTogetherWithCourses() {
        User user = User.reconstitute(7L, "2023001217", "小明", "a@b.cn", "hash",
                Role.STUDENT, UserStatus.ACTIVE, true, "计算机学院", "计科2301", Instant.now(), 0);
        given(users.findById(7L)).willReturn(Optional.of(user));
        given(courseService.myCourses(7L)).willReturn(List.of(
                new CourseView(11L, "DS101", "数据结构", "2026-秋", 5L, "王老师", "STUDENT")));

        MeView me = service.me(7L);

        assertThat(me.username()).isEqualTo("2023001217");
        assertThat(me.displayName()).isEqualTo("小明");
        assertThat(me.role()).isEqualTo(Role.STUDENT);
        assertThat(me.verified()).isTrue();
        assertThat(me.courses()).hasSize(1);
    }

    @Test
    void meThrowsNotFoundForMissingUser() {
        given(users.findById(99L)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.me(99L))
                .isInstanceOf(NotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "ID-4001");
    }
}
