package com.capitec.fraudengine.engine;

/**
 * Strategy interface for fraud detection rules.
 * Each implementation encapsulates a single fraud detection heuristic.
 */
public interface FraudRule {

    /**
     * Unique name for this rule used in alerts and configuration.
     */
    String getName();

    /**
     * Whether this rule is currently active.
     */
    boolean isEnabled();

    /**
     * Evaluate the rule against the given context and return a result.
     */
    RuleResult evaluate(EvaluationContext context);
}
