package com.campusoverflow.reputation.application;

import com.campusoverflow.reputation.api.event.ReputationChangedEvent;
import com.campusoverflow.reputation.domain.BadgePolicy;
import com.campusoverflow.reputation.domain.LedgerEntry;
import com.campusoverflow.reputation.domain.LedgerRepository;
import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import com.campusoverflow.reputation.domain.ReputationReason;
import com.campusoverflow.reputation.domain.ReputationRulebook;
import com.campusoverflow.shared.event.EventIds;
import com.campusoverflow.shared.event.IntegrationEventPublisher;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 声誉记账核心：先查重（幂等）→ 改余额 → 追加流水 → 发布 ReputationChanged。
 * 余额与流水在同一事务中提交，保证“余额 = 流水之和”。
 * 处理投票正向计分的每日上限200规则；采纳加分不受该上限约束。
 */
@Service
public class ReputationLedgerService {

    private final ReputationAccountRepository accounts;
    private final LedgerRepository ledger;
    private final BadgeService badges;
    private final IntegrationEventPublisher events;
    private final Clock clock;

    public ReputationLedgerService(ReputationAccountRepository accounts,
                                   LedgerRepository ledger,
                                   BadgeService badges,
                                   IntegrationEventPublisher events,
                                   Clock clock) {
        this.accounts = accounts;
        this.ledger = ledger;
        this.badges = badges;
        this.events = events;
        this.clock = clock;
    }

    /**
     * @return true 表示本次确实记账；false 表示重复事件已被忽略或增量为 0 / 被上限裁剪为0。
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean record(long userId,
                          String sourceEventId,
                          ReputationReason reason,
                          int delta,
                          String refType,
                          long refId) {
        // 幂等判断：增量0 或者 该事件已经处理过，直接返回不做任何操作
        if (delta == 0 || ledger.exists(sourceEventId, userId, reason)) {
            return false;
        }

        int effectiveDelta = delta;
        // 仅【投票类正向加分】执行每日上限200；采纳加分不受此限制
        if (delta > 0
                && (reason == ReputationReason.QUESTION_VOTE
                || reason == ReputationReason.ANSWER_VOTE)) {
            Instant dayStart = ReputationRulebook.getUtcDayStart(clock.instant());
            int gainedToday = ledger.sumPositiveVoteDeltaSince(userId, dayStart);
            effectiveDelta = ReputationRulebook.applyDailyCap(delta, gainedToday);
            // 被上限裁剪后有效增量为0，直接返回，不记账
            if (effectiveDelta == 0) {
                return false;
            }
        }

        // 账户不存在自动开户，初始悬赏积分0
        ReputationAccount account = accounts.findByUserId(userId)
                .orElseGet(() -> ReputationAccount.open(userId, 0));

        account.applyReputation(effectiveDelta);
        accounts.save(account);

        ledger.append(LedgerEntry.of(
                userId,
                sourceEventId,
                reason,
                effectiveDelta,
                refType,
                refId,
                clock.instant()
        ));

        events.publish(new ReputationChangedEvent(
                EventIds.next(),
                clock.instant(),
                userId,
                effectiveDelta,
                account.reputation(),
                reason.name()
        ));

        // 根据更新后的声誉，尝试授予对应徽章
        BadgePolicy.forReputation(account.reputation())
                .forEach(b -> badges.grant(userId, b));

        return true;
    }
}
