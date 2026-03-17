package com.capitec.fraudengine.engine.rules;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.engine.EvaluationContext;
import com.capitec.fraudengine.engine.FraudRule;
import com.capitec.fraudengine.engine.RuleResult;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Detects impossible travel: a transaction from a different country
 * within a configured time window of a previous transaction.
 * This is a high-confidence fraud signal when the window is short.
 */
@Component
public class RapidLocationChangeRule implements FraudRule {

    public static final String NAME = "RAPID_LOCATION_CHANGE";

    private final FraudRuleProperties.RapidLocationChange config;

    public RapidLocationChangeRule(FraudRuleProperties props) {
        this.config = props.getRapidLocationChange();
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

        if (tx.getCountryCode() == null) {
            return RuleResult.notTriggered(NAME);
        }

        OffsetDateTime windowStart = tx.getTimestamp().minusHours(config.getWindowHours());

        Optional<Transaction> conflictingTx = context.getRecentCustomerTransactions().stream()
                .filter(t -> !t.getId().equals(tx.getId()))
                .filter(t -> t.getTimestamp().isAfter(windowStart))
                .filter(t -> t.getCountryCode() != null)
                .filter(t -> !t.getCountryCode().equalsIgnoreCase(tx.getCountryCode()))
                .findFirst();

        if (conflictingTx.isPresent()) {
            Transaction prior = conflictingTx.get();
            return RuleResult.triggered(
                    NAME,
                    config.getRiskScore(),
                    String.format(
                            "Impossible travel detected: transaction in %s occurred within %d hour(s) of transaction in %s",
                            tx.getCountryCode(), config.getWindowHours(), prior.getCountryCode()
                    )
            );
        }

        return RuleResult.notTriggered(NAME);
    }
}
