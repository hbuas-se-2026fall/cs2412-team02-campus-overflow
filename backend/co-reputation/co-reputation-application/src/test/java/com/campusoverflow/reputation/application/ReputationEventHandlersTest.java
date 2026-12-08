package com.campusoverflow.reputation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.identity.api.event.UserRegisteredEvent;
import com.campusoverflow.qa.api.event.AnswerAcceptedEvent;
import com.campusoverflow.qa.api.event.VoteCastEvent;
import com.campusoverflow.reputation.domain.LedgerRepository;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.reputation.domain.ReputationReason;
import com.campusoverflow.shared.security.Role;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReputationEventHandlersTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    @Mock
    private ReputationAccountRepository accounts;
    @Mock
    private LedgerRepository ledger;
    @Mock
    private ReputationLedgerService ledgerService;
    @Mock
    private BadgeService badges;
    @Mock
    private BountyService bounties;

    private ReputationEventHandlers handlers;

    @BeforeEach
    void setUp() {
        handlers = new ReputationEventHandlers(accounts, ledger, ledgerService, badges, bounties);
    }

    @Test
    void votePassesRawDeltaAndTargetTypeToLedgerService() {
        VoteCastEvent event = new VoteCastEvent("vote-1", NOW, "ANSWER", 99L, 33L, 44L, 22L, 0, 1);

        handlers.on(event);

        ArgumentCaptor<Integer> delta = ArgumentCaptor.forClass(Integer.class);
        verify(ledgerService).record(eq(33L), eq("vote-1"), eq(ReputationReason.ANSWER_VOTE), delta.capture(),
                eq("ANSWER"), eq(99L));
        assertThat(delta.getValue()).isEqualTo(10);
    }

    @Test
    void questionVoteUsesQuestionVoteReason() {
        VoteCastEvent event = new VoteCastEvent("vote-q", NOW, "QUESTION", 99L, 33L, 44L, 22L, 0, 1);

        handlers.on(event);

        verify(ledgerService).record(33L, "vote-q", ReputationReason.QUESTION_VOTE, 10, "QUESTION", 99L);
    }

    @Test
    void voteOnOwnContentIsIgnored() {
        VoteCastEvent event = new VoteCastEvent("vote-2", NOW, "QUESTION", 99L, 33L, 33L, 22L, 0, 1);

        handlers.on(event);

        verify(ledgerService, never()).record(anyLong(), any(), any(), anyInt(), any(), anyLong());
    }

    @Test
    void acceptedAnswerStillSettlesBountyWhenDeltaIsZero() {
        AnswerAcceptedEvent event = new AnswerAcceptedEvent("accept-1", NOW, 11L, 22L, 33L, 33L, 33L, "标题");
        when(ledgerService.record(33L, "accept-1", ReputationReason.ANSWER_ACCEPTED, 0, "ANSWER", 11L))
                .thenReturn(false);

        handlers.on(event);

        verify(ledgerService).record(33L, "accept-1", ReputationReason.ANSWER_ACCEPTED, 0, "ANSWER", 11L);
        verify(bounties).settleOnAccept(22L, 11L, 33L, "accept-1");
    }

    @Test
    void registrationOpensAccountWithRoleInitialPoints() {
        when(accounts.findByUserId(9L)).thenReturn(Optional.empty());
        when(accounts.save(any())).thenAnswer(inv -> inv.getArgument(0));

        handlers.on(new UserRegisteredEvent("user-1", NOW, 9L, "王老师", Role.TEACHER));

        ArgumentCaptor<com.campusoverflow.reputation.domain.ReputationAccount> captor =
                ArgumentCaptor.forClass(com.campusoverflow.reputation.domain.ReputationAccount.class);
        verify(accounts).save(captor.capture());
        assertThat(captor.getValue().availablePoints()).isEqualTo(1000);
        assertThat(captor.getValue().reputation()).isZero();
    }
}