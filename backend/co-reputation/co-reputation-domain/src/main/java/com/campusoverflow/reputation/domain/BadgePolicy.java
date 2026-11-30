package com.campusoverflow.reputation.domain;

import java.util.EnumSet;
import java.util.Set;

/** 徽章授予规则（纯函数，易于测试与扩展）。 */
public final class BadgePolicy {

    private BadgePolicy() {
    }

    /** 采纳数徽章：1 个 → 初露锋芒；10 个 → 解惑达人。 */
    public static Set<BadgeType> forAcceptedCount(long acceptedCount) {
        Set<BadgeType> result = EnumSet.noneOf(BadgeType.class);
        if (acceptedCount >= 1) {
            result.add(BadgeType.FIRST_ACCEPTED);
        }
        if (acceptedCount >= 10) {
            result.add(BadgeType.HELPER_10);
        }
        return result;
    }

    /** 声誉徽章：100 → 小有名气；1000 → 德高望重；同时达成时全部返回。 */
    public static Set<BadgeType> forReputation(int reputation) {
        Set<BadgeType> result = EnumSet.noneOf(BadgeType.class);
        if (reputation >= 100) {
            result.add(BadgeType.REPUTATION_100);
        }
        if (reputation >= 1000) {
            result.add(BadgeType.REPUTATION_1000);
        }
        return result;
    }
}