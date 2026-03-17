package com.capitec.fraudengine.engine;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Orchestrates the evaluation of all registered fraud rules against a transaction context.
 * Rules are collected via Spring's DI — add a new rule bean and it is automatically included.
 */
@Slf4j
@Component
public class FraudRuleEngine {

    private final List<FraudRule> rules;
    private final int alertThreshold;

    public FraudRuleEngine(
            List<FraudRule> rules,
            @Value("${fraud.alert.risk-threshold:40}") int alertThreshold
    ) {
        this.rules = rules;
        this.alertThreshold = alertThreshold;
        log.info("Fraud rule engine initialised with {} rules, alert threshold={}",
                rules.size(), alertThreshold);
    }

    public FraudEvaluation evaluate(EvaluationContext context) {
        String txRef = context.getTransaction().getReference();
        log.debug("Evaluating transaction ref={}", txRef);

        List<RuleResult> results = rules.stream()
                .filter(FraudRule::isEnabled)
                .map(rule -> {
                    try {
                        RuleResult result = rule.evaluate(context);
                        if (result.triggered()) {
                            log.debug("Rule '{}' triggered for tx={} score={}",
                                    rule.getName(), txRef, result.riskScore());
                        }
                        return result;
                    } catch (Exception e) {
                        log.error("Rule '{}' threw an exception for tx={}: {}",
                                rule.getName(), txRef, e.getMessage(), e);
                        return RuleResult.notTriggered(rule.getName());
                    }
                })
                .toList();

        FraudEvaluation evaluation = FraudEvaluation.from(results, alertThreshold);

        log.info("Evaluation complete tx={} score={} level={} flagged={}",
                txRef, evaluation.totalRiskScore(), evaluation.riskLevel(), evaluation.shouldFlag());

        return evaluation;
    }

    public List<String> getActiveRuleNames() {
        return rules.stream()
                .filter(FraudRule::isEnabled)
                .map(FraudRule::getName)
                .toList();
    }

    public List<String> getAllRuleNames() {
        return rules.stream()
                .map(FraudRule::getName)
                .toList();
    }
}
