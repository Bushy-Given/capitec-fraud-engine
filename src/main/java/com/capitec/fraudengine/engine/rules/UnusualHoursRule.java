package com.capitec.fraudengine.engine.rules;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.engine.EvaluationContext;
import com.capitec.fraudengine.engine.FraudRule;
import com.capitec.fraudengine.engine.RuleResult;
import org.springframework.stereotype.Component;

/**
 * Flags transactions that occur outside normal banking hours.
 * The window wraps midnight (e.g. 23:00 – 05:00).
 */
@Component
public class UnusualHoursRule implements FraudRule {

    public static final String NAME = "UNUSUAL_HOURS";

    private final FraudRuleProperties.UnusualHours config;

    public UnusualHoursRule(FraudRuleProperties props) {
        this.config = props.getUnusualHours();
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public boolean isEnabled() {
        return config.isEnabled();
    }

    @Override
    public RuleResult evaluate(EvaluationContext context) {
        Transaction tx = context.getTransaction();
        int hour = tx.getTimestamp().getHour();

        boolean isDuringRiskyWindow = isInRiskyWindow(hour);

        if (isDuringRiskyWindow) {
            return RuleResult.triggered(
                    NAME,
                    config.getRiskScore(),
                    String.format(
                            "Transaction occurred at %02d:00 — outside normal hours (%02d:00–%02d:00)",
                            hour, config.getStartHour(), config.getEndHour()
                    )
            );
        }

        return RuleResult.notTriggered(NAME);
    }

    private boolean isInRiskyWindow(int hour) {
        int start = config.getStartHour();
        int end = config.getEndHour();

        // Window wraps midnight (e.g. 23 → 05)
        if (start > end) {
            return hour >= start || hour < end;
        }
        return hour >= start && hour < end;
    }
}
