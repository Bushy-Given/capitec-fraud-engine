package com.capitec.fraudengine.engine.rules;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.engine.EvaluationContext;
import com.capitec.fraudengine.engine.FraudRule;
import com.capitec.fraudengine.engine.RuleResult;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Flags transactions when a customer exceeds a defined number of transactions
 * within a rolling time window (card velocity check).
 */
@Component
public class VelocityRule implements FraudRule {

    public static final String NAME = "VELOCITY_CHECK";

    private final FraudRuleProperties.Velocity config;

    public VelocityRule(FraudRuleProperties props) {
        this.config = props.getVelocity();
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
        OffsetDateTime windowStart = tx.getTimestamp().minusMinutes(config.getWindowMinutes());

        List<Transaction> recentTxs = context.getRecentCustomerTransactions().stream()
                .filter(t -> !t.getId().equals(tx.getId()))
                .filter(t -> t.getTimestamp().isAfter(windowStart))
                .toList();

        int count = recentTxs.size();

        if (count >= config.getMaxTransactions()) {
            return RuleResult.triggered(
                    NAME,
                    config.getRiskScore(),
                    String.format(
                            "Customer %s made %d transactions in %d minutes (limit: %d)",
                            tx.getCustomerId(), count + 1, config.getWindowMinutes(), config.getMaxTransactions()
                    )
            );
        }

        return RuleResult.notTriggered(NAME);
    }
}
