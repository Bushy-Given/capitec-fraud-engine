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
 * Detects duplicate transactions: same customer, amount, and merchant
 * within a short rolling window — a strong signal for replay attacks or double-processing.
 */
@Component
public class DuplicateTransactionRule implements FraudRule {

    public static final String NAME = "DUPLICATE_TRANSACTION";

    private final FraudRuleProperties.DuplicateTransaction config;

    public DuplicateTransactionRule(FraudRuleProperties props) {
        this.config = props.getDuplicateTransaction();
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

        if (tx.getMerchantId() == null) {
            return RuleResult.notTriggered(NAME);
        }

        OffsetDateTime windowStart = tx.getTimestamp().minusMinutes(config.getWindowMinutes());

        List<Transaction> duplicates = context.getRecentMerchantTransactions().stream()
                .filter(t -> !t.getId().equals(tx.getId()))
                .filter(t -> t.getTimestamp().isAfter(windowStart))
                .filter(t -> t.getAmount().compareTo(tx.getAmount()) == 0)
                .toList();

        if (!duplicates.isEmpty()) {
            return RuleResult.triggered(
                    NAME,
                    config.getRiskScore(),
                    String.format(
                            "Duplicate transaction detected: same amount (%s %s) at merchant %s within %d minutes",
                            tx.getCurrency(), tx.getAmount(), tx.getMerchantId(), config.getWindowMinutes()
                    )
            );
        }

        return RuleResult.notTriggered(NAME);
    }
}
