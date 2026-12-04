package com.campusoverflow.identity.interfaces;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.campusoverflow.identity.application.CourseService;
import com.campusoverflow.identity.application.CreateCourseCommand;
import com.campusoverflow.identity.domain.CourseRole;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class CourseControllerTest {

    @Mock
    private CourseService courses;

    private CourseController controller;
    private final Actor actor = new Actor(5, "王老师", Role.TEACHER);

    @BeforeEach
    void setUp() {
        controller = new CourseController(courses);
    }

    @Test
    void listWithoutActorPassesNull() {
        given(courses.listAll(null)).willReturn(List.of());
        assertThat(controller.list(Optional.empty())).isEmpty();
    }

    @Test
    void mineDelegatesToService() {
        given(courses.myCourses(5L)).willReturn(List.of());
        assertThat(controller.mine(actor)).isEmpty();
    }

    @Test
    void createReturnsCreatedId() {
        given(courses.create(eq(actor), any(CreateCourseCommand.class))).willReturn(11L);

        var response = controller.create(actor,
                new CourseController.CreateCourseRequest("ds101", "数据结构", "2026-秋"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).containsEntry("id", 11L);
    }

    @Test
    void joinAndAssignRoleReturnNoContent() {
        assertThat(controller.join(actor, 11L).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        then(courses).should().join(actor, 11L);

        assertThat(controller.assignRole(actor, 11L, 7L,
                new CourseController.AssignRoleRequest(CourseRole.TA)).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        then(courses).should().assignRole(actor, 11L, 7L, CourseRole.TA);
    }

    @Test
    void membersDelegatesToService() {
        given(courses.members(11L)).willReturn(List.of());
        assertThat(controller.members(11L)).isEmpty();
    }
}
