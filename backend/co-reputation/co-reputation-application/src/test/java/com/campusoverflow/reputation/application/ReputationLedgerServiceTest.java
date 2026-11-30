package com.campusoverflow.reputation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.campusoverflow.qa.api.event.AnswerAcceptedEvent;
import com.campusoverflow.qa.api.event.VoteCastEvent;
import com.campusoverflow.reputation.domain.LedgerRepository;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.reputation.domain.ReputationReason;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReputationLedgerServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    @Mock
    private ReputationAccountRepository accounts;
    @Mock
    private LedgerRepository ledger;
    @Mock
    private BadgeService badges;
    @Mock
    private com.campusoverflow.shared.event.IntegrationEventPublisher events;

    private ReputationLedgerService service;

    @BeforeEach
    void setUp() {
        service = new ReputationLedgerService(accounts, ledger, badges, events,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void replayedEventIsIgnoredByLedgerUniqueKey() {
        when(ledger.exists("evt-1", 7L, ReputationReason.ANSWER_ACCEPTED)).thenReturn(true);

        boolean recorded = service.record(7L, "evt-1", ReputationReason.ANSWER_ACCEPTED, 15, "ANSWER", 3L);

        assertThat(recorded).isFalse();
        verifyNoInteractions(accounts, events);
        verify(badges, never()).grant(anyLong(), any());
    }

    @Test
    void firstDeliveryAppliesDeltaAndPublishesEvent() {
        ReputationAccount account = ReputationAccount.reconstitute(7L, 95, 0, 0, 0);
        when(ledger.exists("evt-1", 7L, ReputationReason.ANSWER_ACCEPTED)).thenReturn(false);
        when(accounts.findByUserId(7L)).thenReturn(Optional.of(account));
        when(accounts.save(any())).thenReturn(account);

        boolean recorded = service.record(7L, "evt-1", ReputationReason.ANSWER_ACCEPTED, 15, "ANSWER", 3L);

        assertThat(recorded).isTrue();
        assertThat(account.reputation()).isEqualTo(110);
        verify(ledger).append(any());
        verify(events).publish(any());
        verify(badges).grant(7L, com.campusoverflow.reputation.domain.BadgeType.REPUTATION_100);
    }

    @Test
    void zeroDeltaIsNotWrittenToLedger() {
        boolean recorded = service.record(7L, "evt-0", ReputationReason.ANSWER_ACCEPTED, 0, "ANSWER", 3L);

        assertThat(recorded).isFalse();
        verifyNoInteractions(accounts, events, badges);
    }
}