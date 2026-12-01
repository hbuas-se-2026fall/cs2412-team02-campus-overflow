package com.campusoverflow.reputation.infrastructure.persistence;

import com.campusoverflow.reputation.domain.ReputationAccount;
import com.campusoverflow.reputation.domain.ReputationAccountRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 仓储适配器：实现domain定义的ReputationAccountRepository端口
 */
@Repository
public class ReputationAccountJpaRepository implements ReputationAccountRepository {

    private final JpaReputationAccountRepo jpaReputationAccountRepo;

    public ReputationAccountJpaRepository(JpaReputationAccountRepo jpaReputationAccountRepo) {
        this.jpaReputationAccountRepo = jpaReputationAccountRepo;
    }

    @Override
    public Optional<ReputationAccount> findByUserId(long userId) {
        return jpaReputationAccountRepo.findByUserId(userId);
    }

    @Override
    public ReputationAccount save(ReputationAccount account) {
        return jpaReputationAccountRepo.save(account);
    }
}
