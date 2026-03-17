package com.capitec.fraudengine.engine.rules;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.engine.EvaluationContext;
import com.capitec.fraudengine.engine.FraudRule;
import com.capitec.fraudengine.engine.RuleResult;
import org.springframework.stereotype.Component;

/**
 * Flags individual transactions that exceed a configured amount threshold.
 */
@Component
public class LargeAmountRule implements FraudRule {

    public static final String NAME = "LARGE_AMOUNT";

    private final FraudRuleProperties.LargeAmount config;

    public LargeAmountRule(FraudRuleProperties props) {
        this.config = props.getLargeAmount();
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

        if (tx.getAmount().compareTo(config.getThreshold()) > 0) {
            return RuleResult.triggered(
                    NAME,
                    config.getRiskScore(),
                    String.format(
                            "Transaction amount %s %s exceeds threshold of %s",
                            tx.getCurrency(), tx.getAmount(), config.getThreshold()
                    )
            );
        }

        return RuleResult.notTriggered(NAME);
    }
}
