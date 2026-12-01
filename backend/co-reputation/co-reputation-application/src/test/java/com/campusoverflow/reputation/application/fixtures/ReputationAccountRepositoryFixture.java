package com.campusoverflow.reputation.application.fixtures;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class ReputationAccountRepositoryFixture {
    private final Map<Long, ReputationAccountFixture> map = new HashMap<>();

    public Optional<ReputationAccountFixture> findById(Long id) {
        return Optional.ofNullable(map.get(id));
    }

    public void save(ReputationAccountFixture account) {
        map.put(account.getUserId(), account);
    }
}
