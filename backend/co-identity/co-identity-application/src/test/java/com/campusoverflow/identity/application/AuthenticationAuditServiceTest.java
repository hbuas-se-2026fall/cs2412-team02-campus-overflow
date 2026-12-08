package com.campusoverflow.identity.application;

import static org.mockito.BDDMockito.then;

import com.campusoverflow.shared.audit.AuditTrail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthenticationAuditServiceTest {

    @Mock
    private AuditTrail audit;

    private AuthenticationAuditService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationAuditService(audit);
    }

    @Test
    void loginSucceededRecordsMaskedUsername() {
        service.loginSucceeded(42L, "2023001217");
        then(audit).should().record("LOGIN_SUCCESS", 42L, "USER", "42", "2023****17");
    }

    @Test
    void loginFailedRecordsNullActorAndReason() {
        service.loginFailed("2023001217", "BadCredentialsException");
        then(audit).should().record("LOGIN_FAILURE", null, "USER", null,
                "2023****17 BadCredentialsException");
    }
}
