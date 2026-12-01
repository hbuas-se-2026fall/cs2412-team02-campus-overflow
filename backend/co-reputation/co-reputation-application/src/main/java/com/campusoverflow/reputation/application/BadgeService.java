package com.campusoverflow.reputation.application;

import com.campusoverflow.reputation.domain.BadgeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * walking‑skeleton：徽章完整业务逻辑归属组员D，Sprint‑3实现
 */
@Service
public class BadgeService {

    @Transactional(propagation = Propagation.MANDATORY)
    public void grant(long userId, BadgeType type) {
        // walking‑skeleton：徽章授予业务逻辑，组员D后续实现
    }
}
