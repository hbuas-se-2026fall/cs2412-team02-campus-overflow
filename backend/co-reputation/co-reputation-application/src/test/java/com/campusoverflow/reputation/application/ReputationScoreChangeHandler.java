package com.campusoverflow.reputation.application;

import com.campusoverflow.reputation.application.fixtures.DuplicateEventCheckerFixture;
import com.campusoverflow.reputation.application.fixtures.ReputationAccountFixture;
import com.campusoverflow.reputation.application.fixtures.ReputationAccountRepositoryFixture;
import com.campusoverflow.reputation.application.fixtures.ReputationEventPublisherFixture;
import com.campusoverflow.reputation.application.fixtures.ScoreChangeEventFixture;

public class ReputationScoreChangeHandler {
    private final ReputationAccountRepositoryFixture repository;
    private final ReputationEventPublisherFixture publisher;
    private DuplicateEventCheckerFixture checker;

    public ReputationScoreChangeHandler(ReputationAccountRepositoryFixture repository, ReputationEventPublisherFixture publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public ReputationScoreChangeHandler(ReputationAccountRepositoryFixture repository,
                                        ReputationEventPublisherFixture publisher,
                                        DuplicateEventCheckerFixture checker) {
        this.repository = repository;
        this.publisher = publisher;
        this.checker = checker;
    }

    public void onScoreChanged(ScoreChangeEventFixture event) {
        if (checker != null && checker.isDuplicate(event)) {
            return;
        }
        var account = repository.findById(event.getUserId())
                .orElse(new ReputationAccountFixture(event.getUserId(), 0));
        account.setScore(account.getScore() + event.getDeltaScore());
        repository.save(account);
        publisher.publish(event);
    }
}
