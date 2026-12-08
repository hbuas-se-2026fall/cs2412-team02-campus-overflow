package com.campusoverflow.reputation.application.fixtures;

public class ReputationEventPublisherFixture {
    private int count = 0;

    public void publish(Object event) {
        count++;
    }

    public int publishedCount() {
        return count;
    }
}
