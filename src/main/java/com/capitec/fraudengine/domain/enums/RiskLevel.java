package com.capitec.fraudengine.domain.enums;

public enum RiskLevel {
    LOW(0, 30),
    MEDIUM(31, 60),
    HIGH(61, 80),
    CRITICAL(81, Integer.MAX_VALUE);

    private final int minScore;
    private final int maxScore;

    RiskLevel(int minScore, int maxScore) {
        this.minScore = minScore;
        this.maxScore = maxScore;
    }

    public static RiskLevel fromScore(int score) {
        for (RiskLevel level : values()) {
            if (score >= level.minScore && score <= level.maxScore) {
                return level;
            }
        }
        return CRITICAL;
    }

    public int getMinScore() { return minScore; }
    public int getMaxScore() { return maxScore; }
}
