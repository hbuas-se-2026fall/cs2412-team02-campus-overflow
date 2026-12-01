package com.campusoverflow.reputation.domain;

import java.util.Optional;

/**
 * 仓储端口（Domain层定义，Infrastructure层提供适配器实现）
 * 无Spring/JPA相关注解，遵守FF‑1架构约束：domain不依赖框架
 */
public interface ReputationAccountRepository {

    Optional<ReputationAccount> findByUserId(long userId);

    ReputationAccount save(ReputationAccount account);
}
