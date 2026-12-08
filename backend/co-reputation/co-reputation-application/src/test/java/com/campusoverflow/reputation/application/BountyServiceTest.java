package com.campusoverflow.reputation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.qa.api.QaQueryApi;
import com.campusoverflow.qa.api.QuestionRef;
import com.campusoverflow.reputation.api.event.BountyAwardedEvent;
import com.campusoverflow.reputation.api.event.BountyClosedEvent;
import com.campusoverflow.reputation.api.event.BountyOpenedEvent;
import com.campusoverflow.reputation.domain.Bounty;
import com.campusoverflow.reputation.domain.BountyRepository;
import com.campusoverflow.reputation.domain.BountyStatus;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.reputation.domain.ReputationReason;
import com.campusoverflow.shared.audit.AuditTrail;
import com.campusoverflow.shared.event.IntegrationEventPublisher;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BountyServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");
    private static final Actor TEACHER = new Actor(9, "王老师", Role.TEACHER);

    @Mock
    private BountyRepository bounties;
    @Mock
    private ReputationAccountRepository accounts;
    @Mock
    private ReputationLedgerService ledgerService;
    @Mock
    private QaQueryApi qa;
    @Mock
    private IdentityApi identity;
    @Mock
    private IntegrationEventPublisher events;
    @Mock
    private AuditTrail audit;

    private BountyService service;

    @BeforeEach
    void setUp() {
        service = new BountyService(bounties, accounts, ledgerService, qa, identity, events, audit,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void openingBountyFreezesSponsorPointsAndPublishesEvent() {
        when(qa.findQuestion(10L)).thenReturn(Optional.of(new QuestionRef(10, 1, null, "标题", null, false)));
        when(identity.canManageCourse(eq(9L), any())).thenReturn(true);
        ReputationAccount sponsor = ReputationAccount.open(9L, 1000);
        when(accounts.findByUserId(9L)).thenReturn(Optional.of(sponsor));
        when(bounties.save(any())).thenAnswer(invocation -> {
            Bounty bounty = invocation.getArgument(0);
            bounty.assignId(1L);
            return bounty;
        });

        long id = service.open(TEACHER, 10L, 50, 7);

        assertThat(id).isEqualTo(1L);
        assertThat(sponsor.availablePoints()).isEqualTo(950);
        assertThat(sponsor.frozenPoints()).isEqualTo(50);
        verify(events).publish(any(BountyOpenedEvent.class));
        verify(audit).record(eq("BOUNTY_OPEN"), eq(9L), eq("BOUNTY"), eq("1"), any());
    }

    @Test
    void selfAcceptedAnswerClosesBountyAndRefundsSponsor() {
        Bounty bounty = openBountyWithId();
        ReputationAccount sponsor = frozenSponsor();
        when(bounties.findOpenByQuestion(10L)).thenReturn(Optional.of(bounty));
        when(accounts.findByUserId(9L)).thenReturn(Optional.of(sponsor));

        service.settleOnAccept(10L, 11L, 9L, "accept-1");

        assertThat(bounty.status()).isEqualTo(BountyStatus.EXPIRED);
        assertThat(sponsor.availablePoints()).isEqualTo(1000);
        assertThat(sponsor.frozenPoints()).isZero();
        verify(ledgerService, never()).record(anyLong(), any(), any(), any(Integer.class), any(), anyLong());
        verify(events).publish(any(BountyClosedEvent.class));
    }

    @Test
    void acceptingSomeoneElseAnswerAwardsBountyOnce() {
        Bounty bounty = openBountyWithId();
        ReputationAccount sponsor = frozenSponsor();
        when(bounties.findOpenByQuestion(10L)).thenReturn(Optional.of(bounty));
        when(accounts.findByUserId(9L)).thenReturn(Optional.of(sponsor));

        service.settleOnAccept(10L, 11L, 3L, "accept-2");

        assertThat(bounty.status()).isEqualTo(BountyStatus.AWARDED);
        assertThat(bounty.winnerId()).isEqualTo(3L);
        assertThat(sponsor.frozenPoints()).isZero();
        assertThat(sponsor.availablePoints()).isEqualTo(950);
        verify(ledgerService).record(eq(3L), eq("accept-2:bounty:1"), eq(ReputationReason.BOUNTY_AWARDED),
                eq(50), eq("BOUNTY"), eq(1L));
        verify(events).publish(any(BountyAwardedEvent.class));

        // 事件重放：悬赏已不在 OPEN 状态，直接返回，不会重复发放
        when(bounties.findOpenByQuestion(10L)).thenReturn(Optional.empty());
        service.settleOnAccept(10L, 11L, 3L, "accept-2");
        verify(ledgerService).record(anyLong(), any(), any(), any(Integer.class), any(), anyLong());
    }

    private Bounty openBountyWithId() {
        Bounty bounty = Bounty.open(10L, true, TEACHER, true, 50, 7, NOW);
        bounty.assignId(1L);
        return bounty;
    }

    private ReputationAccount frozenSponsor() {
        ReputationAccount sponsor = ReputationAccount.open(9L, 1000);
        sponsor.freezePoints(50);
        return sponsor;
    }
}