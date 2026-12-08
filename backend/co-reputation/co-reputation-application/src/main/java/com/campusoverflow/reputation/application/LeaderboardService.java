package com.campusoverflow.reputation.application;

import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.identity.api.UserSummary;
import com.campusoverflow.reputation.api.event.ReputationChangedEvent;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.shared.event.ProcessedEventStore;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 排行榜：周/月/学期榜来自 Redis ZSET，总榜直接读账户表。 */
@Service
public class LeaderboardService {

    private final LeaderboardStore store;
    private final ReputationAccountRepository accounts;
    private final IdentityApi identity;
    private final ProcessedEventStore processed;
    private final Clock clock;

    public LeaderboardService(LeaderboardStore store, ReputationAccountRepository accounts, IdentityApi identity,
                              ProcessedEventStore processed, Clock clock) {
        this.store = store;
        this.accounts = accounts;
        this.identity = identity;
        this.processed = processed;
        this.clock = clock;
    }

    /** 订阅 ReputationChanged 维护 Redis 榜单；processed_event 保证事件重放不会重复加分。 */
    @EventListener
    @Transactional
    public void on(ReputationChangedEvent e) {
        if (!processed.markProcessed(e.eventId(), "leaderboard")) {
            return;
        }
        store.increment(e.userId(), e.delta(), e.occurredAt());
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryView> top(LeaderboardPeriod period, int limit) {
        int size = Math.max(1, Math.min(limit, 100));
        if (period == LeaderboardPeriod.ALL) {
            List<ReputationAccount> rows = accounts.topByReputation(size);
            Map<Long, UserSummary> users = identity.findUsers(rows.stream().map(ReputationAccount::userId).toList());
            List<LeaderboardEntryView> result = new ArrayList<>(rows.size());
            int rank = 1;
            for (ReputationAccount account : rows) {
                result.add(toView(rank++, account.userId(), account.reputation(), users.get(account.userId())));
            }
            return result;
        }
        List<LeaderboardStore.Entry> entries = store.top(period, clock.instant(), size);
        Map<Long, UserSummary> users = identity.findUsers(entries.stream().map(LeaderboardStore.Entry::userId).toList());
        List<LeaderboardEntryView> result = new ArrayList<>(entries.size());
        int rank = 1;
        for (LeaderboardStore.Entry entry : entries) {
            result.add(toView(rank++, entry.userId(), entry.score(), users.get(entry.userId())));
        }
        return result;
    }

    private static LeaderboardEntryView toView(int rank, long userId, long score, UserSummary user) {
        String displayName = user == null ? "用户" + userId : user.displayName();
        boolean verified = user != null && user.verified();
        return new LeaderboardEntryView(rank, userId, displayName, verified, score);
    }
}