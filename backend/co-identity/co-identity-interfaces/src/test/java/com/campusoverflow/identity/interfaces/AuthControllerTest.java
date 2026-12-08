package com.campusoverflow.identity.interfaces;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.campusoverflow.identity.application.AuthenticationAuditService;
import com.campusoverflow.identity.application.LoginThrottle;
import com.campusoverflow.identity.application.UserQueryService;
import com.campusoverflow.identity.application.UserRegistrationService;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.ActorAware;
import com.campusoverflow.shared.security.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRegistrationService registration;
    @Mock
    private UserQueryService userQuery;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private SecurityContextRepository securityContextRepository;
    @Mock
    private LoginThrottle throttle;
    @Mock
    private AuthenticationAuditService authAudit;

    private AuthController controller;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private final AuthController.LoginRequest loginRequest = new AuthController.LoginRequest("u", "p");

    @BeforeEach
    void setUp() {
        controller = new AuthController(registration, userQuery, authenticationManager,
                securityContextRepository, throttle, authAudit);
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void blockedAccountIsRejectedBeforeAuthentication() {
        given(throttle.isBlocked("u")).willReturn(true);

        assertThatThrownBy(() -> controller.login(loginRequest, request, response))
                .isInstanceOf(LockedException.class);
        then(authenticationManager).shouldHaveNoInteractions();
        then(authAudit).should().loginFailed("u", "THROTTLED");
    }

    @Test
    void failedAuthenticationRecordsFailure() {
        given(throttle.isBlocked("u")).willReturn(false);
        given(authenticationManager.authenticate(any(Authentication.class)))
                .willThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> controller.login(loginRequest, request, response))
                .isInstanceOf(BadCredentialsException.class);
        then(throttle).should().recordFailure("u");
        then(authAudit).should().loginFailed("u", "BadCredentialsException");
        then(throttle).should(never()).reset(anyString());
    }

    @Test
    void successfulLoginResetsThrottleAndSavesContext() {
        Authentication authentication = mock(Authentication.class);
        ActorAware principal = () -> new Actor(7L, "小明", Role.STUDENT);
        given(authentication.getPrincipal()).willReturn(principal);
        given(authenticationManager.authenticate(any(Authentication.class))).willReturn(authentication);

        controller.login(loginRequest, request, response);

        then(throttle).should().reset("u");
        then(authAudit).should().loginSucceeded(7L, "u");
        then(securityContextRepository).should().saveContext(any(), any(), any());
        then(userQuery).should().me(7L);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(authentication);
    }

    @Test
    void registerDelegatesToApplicationService() {
        AuthController.RegisterRequest req = new AuthController.RegisterRequest(
                "2023001217", "小明", "a@b.cn", "Passw0rd!", null, null);
        given(registration.register(any())).willReturn(7L);

        assertThat(controller.register(req).getBody()).containsEntry("id", 7L);
    }
}
