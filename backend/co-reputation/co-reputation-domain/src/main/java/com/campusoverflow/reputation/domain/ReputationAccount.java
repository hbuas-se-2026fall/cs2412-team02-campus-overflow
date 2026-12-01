package com.campusoverflow.reputation.domain;

import com.campusoverflow.shared.domain.BusinessRuleException;

/**
 * 声誉账户。不变量：reputation 恒等于该用户所有账本流水 delta 之和（由对账任务 FF‑8 验证）。
 * 悬赏积分 = 可用 + 冻结，冻结部分在悬赏结算或到期时释放。
 */
public class ReputationAccount {

    private final long userId;
    private int reputation;
    private int availablePoints;
    private int frozenPoints;
    private final int version;

    private ReputationAccount(long userId, int reputation, int availablePoints, int frozenPoints, int version) {
        this.userId = userId;
        this.reputation = reputation;
        this.availablePoints = availablePoints;
        this.frozenPoints = frozenPoints;
        this.version = version;
    }

    public static ReputationAccount open(long userId, int initialPoints) {
        requirePositive(initialPoints);
        // 新建账户：声誉0，可用=传入初始悬赏积分，冻结0，版本从0开始
        return new ReputationAccount(userId, 0, initialPoints, 0, 0);
    }

    public static ReputationAccount reconstitute(long userId, int reputation, int availablePoints, int frozenPoints,
                                                 int version) {
        return new ReputationAccount(userId, reputation, availablePoints, frozenPoints, version);
    }

    /** 只允许通过账本流水改变声誉（由应用服务保证先写流水）。 */
    public void applyReputation(int delta) {
        // 不做负数截断，遵守不变量：账户reputation = 全部流水总和
        this.reputation = this.reputation + delta;
    }

    public void freezePoints(int points) {
        requirePositive(points);
        if (availablePoints < points) {
            throw new BusinessRuleException("REP-1002", "可用悬赏积分不足");
        }
        availablePoints -= points;
        frozenPoints += points;
    }

    /** 悬赏成功发放：冻结积分转出给获奖者（以声誉形式），发起人账户中消失。 */
    public void spendFrozen(int points) {
        requirePositive(points);
        ensureFrozen(points);
        frozenPoints -= points;
    }

    /** 悬赏到期：冻结积分退回可用。 */
    public void refundFrozen(int points) {
        requirePositive(points);
        ensureFrozen(points);
        frozenPoints -= points;
        availablePoints += points;
    }

    private void ensureFrozen(int points) {
        if (frozenPoints < points) {
            throw new BusinessRuleException("REP-1002", "冻结积分不足");
        }
    }

    private static void requirePositive(int points) {
        if (points < 0) {
            throw new BusinessRuleException("REP-1006", "积分不能为负数");
        }
    }

    public long userId() { return userId; }
    public int reputation() { return reputation; }
    public int availablePoints() { return availablePoints; }
    public int frozenPoints() { return frozenPoints; }
    public int version() { return version; }
}
