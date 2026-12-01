package com.campusoverflow.reputation.application;

import com.campusoverflow.reputation.application.fixtures.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class ReputationEventHandlersTest {

    @Test
    void testPublishScoreChangeEvent() {
        ScoreChangeEventFixture event = new ScoreChangeEventFixture(1L, 10);
        ReputationAccountRepositoryFixture repo = new ReputationAccountRepositoryFixture();
        ReputationEventPublisherFixture publisher = new ReputationEventPublisherFixture();

        ReputationScoreChangeHandler handler = new ReputationScoreChangeHandler(repo, publisher);
        handler.onScoreChanged(event);

        var account = repo.findById(1L);
        assertTrue(account.isPresent());
        assertEquals(10, account.get().getScore());
    }

    @Test
    void testDuplicateEventSkip() {
        ScoreChangeEventFixture event = new ScoreChangeEventFixture(2L, 5);
        ReputationAccountRepositoryFixture repo = new ReputationAccountRepositoryFixture();
        ReputationEventPublisherFixture publisher = new ReputationEventPublisherFixture();
        DuplicateEventCheckerFixture checker = new DuplicateEventCheckerFixture();

        ReputationScoreChangeHandler handler = new ReputationScoreChangeHandler(repo, publisher, checker);
        handler.onScoreChanged(event);
        handler.onScoreChanged(event);

        assertEquals(1, publisher.publishedCount());
    }
}
