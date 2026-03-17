package com.capitec.fraudengine.engine.rules;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.engine.EvaluationContext;
import com.capitec.fraudengine.engine.FraudRule;
import com.capitec.fraudengine.engine.RuleResult;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Flags transactions at merchants in high-risk categories
 * (gambling, cryptocurrency exchanges, wire transfers, etc.).
 * Uses standard ISO 18245 Merchant Category Code (MCC) group names.
 */
@Component
public class HighRiskMerchantRule implements FraudRule {

    public static final String NAME = "HIGH_RISK_MERCHANT";

    private static final Set<String> HIGH_RISK_CATEGORIES = Set.of(
            "GAMBLING",
            "CRYPTOCURRENCY",
            "WIRE_TRANSFER",
            "MONEY_SERVICES",
            "ADULT_CONTENT",
            "PAWN_SHOP",
            "FOREX_DEALER"
    );

    private final FraudRuleProperties.HighRiskMerchant config;

    public HighRiskMerchantRule(FraudRuleProperties props) {
        this.config = props.getHighRiskMerchant();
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
        String category = tx.getMerchantCategory();

        if (category != null && HIGH_RISK_CATEGORIES.contains(category.toUpperCase())) {
            return RuleResult.triggered(
                    NAME,
                    config.getRiskScore(),
                    String.format(
                            "Transaction at high-risk merchant category: %s (merchant: %s)",
                            category, tx.getMerchantName() != null ? tx.getMerchantName() : tx.getMerchantId()
                    )
            );
        }

        return RuleResult.notTriggered(NAME);
    }

    public static Set<String> getHighRiskCategories() {
        return HIGH_RISK_CATEGORIES;
    }
}
