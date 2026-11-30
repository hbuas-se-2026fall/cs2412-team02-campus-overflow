package com.campusoverflow.reputation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.identity.api.UserSummary;
import com.campusoverflow.reputation.domain.BadgeAward;
import com.campusoverflow.reputation.domain.BadgeRepository;
import com.campusoverflow.reputation.domain.BadgeType;
import com.campusoverflow.reputation.domain.LedgerRepository;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.shared.domain.ForbiddenException;
import com.campusoverflow.shared.security.Actor;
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
class ReputationQueryServiceTest {

    @Mock
    private ReputationAccountRepository accounts;
    @Mock
    private LedgerRepository ledger;
    @Mock
    private BadgeRepository badges;
    @Mock
    private IdentityApi identity;

    private ReputationQueryService service;

    @BeforeEach
    void setUp() {
        service = new ReputationQueryService(accounts, ledger, badges, identity);
    }

    @Test
    void otherViewerCannotSeePointsOrFrozenBalance() {
        when(identity.findUser(7L)).thenReturn(Optional.of(new UserSummary(7L, "小明", Role.STUDENT, true, "计院")));
        when(accounts.findByUserId(7L)).thenReturn(Optional.of(ReputationAccount.reconstitute(7L, 120, 80, 20, 3)));
        when(badges.findByUser(7L)).thenReturn(List.of(new BadgeAward(7L, BadgeType.FIRST_ACCEPTED,
                Instant.parse("2026-10-08T02:00:00Z"))));

        ReputationProfileView view = service.profile(7L, new Actor(2L, "路人", Role.STUDENT));

        assertThat(view.reputation()).isEqualTo(120);
        assertThat(view.availablePoints()).isNull();
        assertThat(view.frozenPoints()).isNull();
        assertThat(view.badges()).extracting(ReputationProfileView.BadgeView::code)
                .containsExactly("FIRST_ACCEPTED");
    }

    @Test
    void ownerCanSeePoints() {
        when(identity.findUser(7L)).thenReturn(Optional.of(new UserSummary(7L, "小明", Role.STUDENT, true, "计院")));
        when(accounts.findByUserId(7L)).thenReturn(Optional.of(ReputationAccount.reconstitute(7L, 120, 80, 20, 3)));
        when(badges.findByUser(7L)).thenReturn(List.of());

        ReputationProfileView view = service.profile(7L, new Actor(7L, "小明", Role.STUDENT));

        assertThat(view.availablePoints()).isEqualTo(80);
        assertThat(view.frozenPoints()).isEqualTo(20);
    }

    @Test
    void ledgerIsPrivateToOwnerAndAdmin() {
        assertThatThrownBy(() -> service.ledger(7L, new Actor(2L, "路人", Role.STUDENT),
                new com.campusoverflow.shared.page.PageRequest(1, 20)))
                .isInstanceOf(ForbiddenException.class);
    }
}