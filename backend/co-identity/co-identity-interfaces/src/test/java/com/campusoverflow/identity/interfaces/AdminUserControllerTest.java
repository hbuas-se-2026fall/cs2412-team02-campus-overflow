package com.campusoverflow.identity.interfaces;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.campusoverflow.identity.application.AdminUserService;
import com.campusoverflow.identity.application.CreateStaffCommand;
import com.campusoverflow.identity.application.UserView;
import com.campusoverflow.shared.page.PageRequest;
import com.campusoverflow.shared.page.PageResult;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class AdminUserControllerTest {

    @Mock
    private AdminUserService admin;

    private AdminUserController controller;
    private final Actor actor = new Actor(1, "admin", Role.ADMIN);

    @BeforeEach
    void setUp() {
        controller = new AdminUserController(admin);
    }

    @Test
    void listBuildsPageRequestFromParameters() {
        given(admin.listByVerification(eq(actor), eq(false), any(PageRequest.class)))
                .willReturn(PageResult.empty(2, 10));

        PageResult<UserView> result = controller.list(actor, false, 2, 10);

        assertThat(result.items()).isEmpty();
        assertThat(result.page()).isEqualTo(2);
    }

    @Test
    void verifyReturnsNoContent() {
        assertThat(controller.verify(actor, 10L).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        then(admin).should().verify(actor, 10L);
    }

    @Test
    void createStaffReturnsCreatedId() {
        given(admin.createStaff(eq(actor), any(CreateStaffCommand.class))).willReturn(20L);

        var response = controller.createStaff(actor,
                new AdminUserController.CreateStaffRequest(
                        "T2001", "王老师", "wang@campus.edu", "Passw0rd!", Role.TEACHER, "计算机学院"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).containsEntry("id", 20L);
    }

    @Test
    void changeRoleReturnsNoContent() {
        assertThat(controller.changeRole(actor, 10L,
                new AdminUserController.ChangeRoleRequest(Role.TA)).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        then(admin).should().changeRole(actor, 10L, Role.TA);
    }

    @Test
    void disableReturnsNoContent() {
        assertThat(controller.disable(actor, 10L).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        then(admin).should().disable(actor, 10L);
    }
}
