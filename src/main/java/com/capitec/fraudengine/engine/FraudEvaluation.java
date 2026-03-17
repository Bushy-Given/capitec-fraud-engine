package com.capitec.fraudengine.engine;

import com.capitec.fraudengine.domain.enums.RiskLevel;

import java.util.List;

/**
 * Aggregated result of running all fraud rules against a transaction.
 */
public record FraudEvaluation(
        int totalRiskScore,
        RiskLevel riskLevel,
        boolean shouldFlag,
        List<RuleResult> triggeredResults,
        List<String> triggeredRuleNames,
        List<String> reasons
) {
    public static FraudEvaluation from(List<RuleResult> allResults, int alertThreshold) {
        List<RuleResult> triggered = allResults.stream()
                .filter(RuleResult::triggered)
                .toList();

        int totalScore = triggered.stream()
                .mapToInt(RuleResult::riskScore)
                .sum();

        // Cap at 100 for consistent scoring
        int cappedScore = Math.min(totalScore, 100);

        RiskLevel level = RiskLevel.fromScore(cappedScore);

        List<String> ruleNames = triggered.stream()
                .map(RuleResult::ruleName)
                .toList();

        List<String> reasons = triggered.stream()
                .map(RuleResult::reason)
                .toList();

        return new FraudEvaluation(
                cappedScore,
                level,
                cappedScore >= alertThreshold,
                triggered,
                ruleNames,
                reasons
        );
    }
}
