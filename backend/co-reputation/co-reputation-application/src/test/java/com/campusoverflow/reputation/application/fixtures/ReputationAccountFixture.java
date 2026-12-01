package com.campusoverflow.reputation.application.fixtures;

public class ReputationAccountFixture {
    private final Long userId;
    private int score;

    public ReputationAccountFixture(Long userId, int score) {
        this.userId = userId;
        this.score = score;
    }

    public Long getUserId() {
        return userId;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }
}
