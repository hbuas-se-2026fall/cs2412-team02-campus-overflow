package com.campusoverflow.reputation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.identity.api.UserSummary;
import com.campusoverflow.reputation.api.event.ReputationChangedEvent;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.shared.event.ProcessedEventStore;
import com.campusoverflow.shared.security.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceTest {

    private static final Instant NOW = Instant.parse("2026-10-08T02:00:00Z");

    @Mock
    private LeaderboardStore store;
    @Mock
    private ReputationAccountRepository accounts;
    @Mock
    private IdentityApi identity;
    @Mock
    private ProcessedEventStore processed;

    private LeaderboardService service;

    @BeforeEach
    void setUp() {
        service = new LeaderboardService(store, accounts, identity, processed, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void incrementsStoreOnceForFreshEvent() {
        ReputationChangedEvent event = new ReputationChangedEvent("e-1", NOW, 5L, 15, 30, "ANSWER_ACCEPTED");
        when(processed.markProcessed("e-1", "leaderboard")).thenReturn(true);

        service.on(event);

        verify(store).increment(5L, 15, NOW);
    }

    @Test
    void ignoresReplayedEvent() {
        ReputationChangedEvent event = new ReputationChangedEvent("e-2", NOW, 5L, 15, 30, "ANSWER_ACCEPTED");
        when(processed.markProcessed("e-2", "leaderboard")).thenReturn(false);

        service.on(event);

        verify(store, never()).increment(anyLong(), anyInt(), any());
    }

    @Test
    void allPeriodReadsAccountsAndRanksThem() {
        when(accounts.topByReputation(2)).thenReturn(List.of(
                ReputationAccount.reconstitute(1L, 300, 0, 0, 1),
                ReputationAccount.reconstitute(2L, 200, 0, 0, 1)));
        when(identity.findUsers(any())).thenReturn(
                Map.of(1L, new UserSummary(1L, "小明", Role.STUDENT, true, "计算机学院")));

        List<LeaderboardEntryView> top = service.top(LeaderboardPeriod.ALL, 2);

        assertThat(top).hasSize(2);
        assertThat(top.get(0).rank()).isEqualTo(1);
        assertThat(top.get(0).userId()).isEqualTo(1L);
        assertThat(top.get(0).displayName()).isEqualTo("小明");
        assertThat(top.get(0).verified()).isTrue();
        assertThat(top.get(0).score()).isEqualTo(300L);
        assertThat(top.get(1).rank()).isEqualTo(2);
        assertThat(top.get(1).displayName()).isEqualTo("用户2");
        assertThat(top.get(1).verified()).isFalse();
    }

    @Test
    void weeklyPeriodUsesRankingStore() {
        when(store.top(eq(LeaderboardPeriod.WEEK), eq(NOW), eq(5)))
                .thenReturn(List.of(new LeaderboardStore.Entry(3L, 42L)));
        when(identity.findUsers(any())).thenReturn(Map.of());

        List<LeaderboardEntryView> top = service.top(LeaderboardPeriod.WEEK, 5);

        assertThat(top).singleElement().satisfies(entry -> {
            assertThat(entry.rank()).isEqualTo(1);
            assertThat(entry.userId()).isEqualTo(3L);
            assertThat(entry.score()).isEqualTo(42L);
            assertThat(entry.displayName()).isEqualTo("用户3");
        });
    }

    @Test
    void limitIsClampedToOneAndOneHundred() {
        when(accounts.topByReputation(1)).thenReturn(List.of());
        service.top(LeaderboardPeriod.ALL, 0);
        verify(accounts).topByReputation(1);

        when(accounts.topByReputation(100)).thenReturn(List.of());
        service.top(LeaderboardPeriod.ALL, 1000);
        verify(accounts).topByReputation(100);
    }
}
