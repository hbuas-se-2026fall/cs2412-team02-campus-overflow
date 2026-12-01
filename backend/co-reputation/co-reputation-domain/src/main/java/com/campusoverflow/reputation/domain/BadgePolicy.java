package com.campusoverflow.reputation.domain;

import java.util.EnumSet;
import java.util.Set;

/** 徽章授予规则（纯函数，易于测试与扩展）。 */
public final class BadgePolicy {

    public static final int HELPER_ACCEPTED_THRESHOLD = 10;
    public static final int REPUTATION_100_THRESHOLD = 100;
    public static final int REPUTATION_1000_THRESHOLD = 1000;

    private BadgePolicy() {
    }

    public static Set<BadgeType> forAcceptedCount(long acceptedCount) {
        Set<BadgeType> badges = EnumSet.noneOf(BadgeType.class);
        if (acceptedCount >= 1) {
            badges.add(BadgeType.FIRST_ACCEPTED);
        }
        if (acceptedCount >= HELPER_ACCEPTED_THRESHOLD) {
            badges.add(BadgeType.HELPER_10);
        }
        return badges;
    }

    public static Set<BadgeType> forReputation(int reputation) {
        Set<BadgeType> badges = EnumSet.noneOf(BadgeType.class);
        if (reputation >= REPUTATION_100_THRESHOLD) {
            badges.add(BadgeType.REPUTATION_100);
        }
        if (reputation >= REPUTATION_1000_THRESHOLD) {
            badges.add(BadgeType.REPUTATION_1000);
        }
        return badges;
    }
}
