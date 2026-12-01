package com.campusoverflow.reputation.domain;

import com.campusoverflow.shared.security.Role;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * 声誉规则手册——把“游戏规则”集中在一处，便于课堂讨论与参数调整。
 * <ul>
 *   <li>回答被采纳 +15（自问自答被采纳不加分）；</li>
 *   <li>被赞 +10，被踩 −2；改投、撤销按“新效果 − 旧效果”计算增量；</li>
 *   <li>反作弊：每人每个自然日（UTC）因被投票获得的正向声誉最多 200。</li>
 * </ul>
 */
public final class ReputationRulebook {

    public static final int ACCEPTED = 15;
    public static final int UPVOTE = 10;
    public static final int DOWNVOTE = -2;
    public static final int DAILY_VOTE_CAP = 200;

    private ReputationRulebook() {
    }

    public static int voteEffect(int value) {
        return switch (value) {
            case 1 -> UPVOTE;
            case -1 -> DOWNVOTE;
            default -> 0;
        };
    }

    public static int voteDelta(int oldValue, int newValue) {
        int oldEff = voteEffect(oldValue);
        int newEff = voteEffect(newValue);
        return newEff - oldEff;
    }

    /**
     * 计算回答被采纳带来的声誉增量，自问自答采纳返回0。
     * @param answerAuthorId 回答作者ID
     * @param questionAuthorId 提问作者ID
     * @return 声誉增量：15 或 0
     */
    public static int acceptedDelta(long answerAuthorId, long questionAuthorId) {
        return answerAuthorId == questionAuthorId ? 0 : ACCEPTED;
    }

    /** 对正向投票增量应用每日上限；负向增量不受限。 */
    public static int applyDailyCap(int delta, int positiveVoteGainToday) {
        // 负数/零直接原样返回，只限制加分
        if (delta <= 0) {
            return delta;
        }
        int remain = Math.max(0, DAILY_VOTE_CAP - positiveVoteGainToday);
        return Math.min(delta, remain);
    }

    /**
     * 获取UTC时区当日0点时刻，用于计算每日投票上限。
     * @param now 当前时间
     * @return UTC当天零点 Instant
     */
    public static Instant getUtcDayStart(Instant now) {
        ZonedDateTime zdt = ZonedDateTime.ofInstant(now, ZoneOffset.UTC);
        return zdt.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    /** 开户时发放的悬赏积分（与声誉是两种不同的“货币”）。 */
    public static int initialPoints(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("role must not be null");
        }
        if (Role.TEACHER.equals(role)) {
            return 1000;
        }
        return 0;
    }
}
