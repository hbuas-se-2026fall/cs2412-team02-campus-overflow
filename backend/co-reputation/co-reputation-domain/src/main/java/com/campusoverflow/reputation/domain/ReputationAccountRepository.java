package com.campusoverflow.reputation.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** 仓储端口（Domain 层定义，Infrastructure 层提供适配器实现）。 */
public interface ReputationAccountRepository {

    Optional<ReputationAccount> findByUserId(long userId);

    List<ReputationAccount> findAllByUserId(Collection<Long> userIds);

    List<ReputationAccount> topByReputation(int limit);

    List<ReputationAccount> findAll();

    ReputationAccount save(ReputationAccount account);
}