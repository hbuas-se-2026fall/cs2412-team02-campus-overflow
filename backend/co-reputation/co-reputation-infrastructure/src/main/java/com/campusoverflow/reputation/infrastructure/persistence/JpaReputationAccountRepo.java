package com.campusoverflow.reputation.infrastructure.persistence;

import com.campusoverflow.reputation.domain.ReputationAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 底层JPA接口，仅本包内部适配器使用（包私有，不对外暴露）
 */
interface JpaReputationAccountRepo extends JpaRepository<ReputationAccount, Long> {
    Optional<ReputationAccount> findByUserId(long userId);
}
