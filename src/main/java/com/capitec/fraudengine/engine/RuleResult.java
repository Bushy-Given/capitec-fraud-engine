package com.capitec.fraudengine.engine;

/**
 * Immutable result from a single fraud rule evaluation.
 */
public record RuleResult(
        String ruleName,
        boolean triggered,
        int riskScore,
        String reason
) {
    public static RuleResult notTriggered(String ruleName) {
        return new RuleResult(ruleName, false, 0, null);
    }

    public static RuleResult triggered(String ruleName, int riskScore, String reason) {
        return new RuleResult(ruleName, true, riskScore, reason);
    }
}
