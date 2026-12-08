package com.campusoverflow.reputation.application.fixtures;

public class ScoreChangeEventFixture {
    private final Long userId;
    private final int deltaScore;

    public ScoreChangeEventFixture(Long userId, int deltaScore) {
        this.userId = userId;
        this.deltaScore = deltaScore;
    }

    public Long getUserId() {
        return userId;
    }

    public int getDeltaScore() {
        return deltaScore;
    }
}
