package com.capitec.fraudengine.engine;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionType;
import com.capitec.fraudengine.engine.rules.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FraudRuleEngineTest {

    private FraudRuleEngine engine;
    private FraudRuleProperties props;

    @BeforeEach
    void setUp() {
        props = new FraudRuleProperties();
        // Use test thresholds (scores already set in defaults)
        props.getLargeAmount().setThreshold(new BigDecimal("10000.00"));
        props.getVelocity().setMaxTransactions(3);

        List<FraudRule> rules = List.of(
                new VelocityRule(props),
                new LargeAmountRule(props),
                new UnusualHoursRule(props),
                new DuplicateTransactionRule(props),
                new HighRiskMerchantRule(props),
                new RapidLocationChangeRule(props)
        );

        engine = new FraudRuleEngine(rules, 40);
    }

    @Test
    void shouldNotFlag_cleanTransaction() {
        Transaction tx = Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-CLEAN-001")
                .customerId("CUST-001")
                .accountNumber("ACC-001")
                .amount(new BigDecimal("500.00"))
                .currency("ZAR")
                .merchantId("MERCHANT-001")
                .merchantCategory("GROCERY")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.POS)
                .countryCode("ZA")
                .timestamp(OffsetDateTime.now().withHour(14).withMinute(0))
                .build();

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(Collections.emptyList())
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        FraudEvaluation evaluation = engine.evaluate(context);

        assertThat(evaluation.shouldFlag()).isFalse();
        assertThat(evaluation.triggeredRuleNames()).isEmpty();
        assertThat(evaluation.totalRiskScore()).isZero();
    }

    @Test
    void shouldFlag_largeAmountTransaction() {
        Transaction tx = Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-LARGE-001")
                .customerId("CUST-002")
                .accountNumber("ACC-002")
                .amount(new BigDecimal("75000.00"))
                .currency("ZAR")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.ONLINE)
                .timestamp(OffsetDateTime.now().withHour(14))
                .build();

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(Collections.emptyList())
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        FraudEvaluation evaluation = engine.evaluate(context);

        assertThat(evaluation.shouldFlag()).isTrue();
        assertThat(evaluation.triggeredRuleNames()).contains(LargeAmountRule.NAME);
    }

    @Test
    void shouldFlag_highRiskMerchant() {
        Transaction tx = Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-GAMBLE-001")
                .customerId("CUST-003")
                .accountNumber("ACC-003")
                .amount(new BigDecimal("200.00"))
                .currency("ZAR")
                .merchantId("CASINO-01")
                .merchantName("Lucky Slots Online")
                .merchantCategory("GAMBLING")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.ONLINE)
                .timestamp(OffsetDateTime.now().withHour(15))
                .build();

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(Collections.emptyList())
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        FraudEvaluation evaluation = engine.evaluate(context);

        assertThat(evaluation.shouldFlag()).isTrue();
        assertThat(evaluation.triggeredRuleNames()).contains(HighRiskMerchantRule.NAME);
    }

    @Test
    void shouldAccumulateScores_multipleRulesTriggered() {
        // Large amount + high risk merchant = combined score
        Transaction tx = Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-MULTI-001")
                .customerId("CUST-004")
                .accountNumber("ACC-004")
                .amount(new BigDecimal("55000.00"))
                .currency("ZAR")
                .merchantId("CRYPTO-01")
                .merchantName("CryptoExchange ZA")
                .merchantCategory("CRYPTOCURRENCY")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.ONLINE)
                .timestamp(OffsetDateTime.now().withHour(2))
                .build();

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(Collections.emptyList())
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        FraudEvaluation evaluation = engine.evaluate(context);

        // Large amount (40) + high risk merchant (40) + unusual hours (20) = 100 (capped)
        assertThat(evaluation.shouldFlag()).isTrue();
        assertThat(evaluation.triggeredRuleNames()).contains(
                LargeAmountRule.NAME, HighRiskMerchantRule.NAME, UnusualHoursRule.NAME);
        assertThat(evaluation.totalRiskScore()).isGreaterThanOrEqualTo(50);
    }

    @Test
    void shouldCapScore_at100() {
        // Trigger all scoring rules to exceed 100
        Transaction tx = Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-ALL-001")
                .customerId("CUST-005")
                .accountNumber("ACC-005")
                .amount(new BigDecimal("99999.00"))
                .currency("ZAR")
                .merchantId("CASINO-02")
                .merchantCategory("GAMBLING")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.ONLINE)
                .countryCode("US")
                .timestamp(OffsetDateTime.now().withHour(2))
                .build();

        Transaction priorTx = Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-PRIOR-001")
                .customerId("CUST-005")
                .accountNumber("ACC-005")
                .amount(new BigDecimal("500.00"))
                .currency("ZAR")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.POS)
                .countryCode("ZA")
                .timestamp(OffsetDateTime.now().minusMinutes(30))
                .build();

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(List.of(priorTx, priorTx, priorTx, priorTx))
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        FraudEvaluation evaluation = engine.evaluate(context);

        assertThat(evaluation.totalRiskScore()).isLessThanOrEqualTo(100);
    }

    @Test
    void getActiveRuleNames_returnsAllEnabledRules() {
        List<String> activeRules = engine.getActiveRuleNames();
        assertThat(activeRules).hasSize(6);
        assertThat(activeRules).contains(
                VelocityRule.NAME,
                LargeAmountRule.NAME,
                UnusualHoursRule.NAME,
                DuplicateTransactionRule.NAME,
                HighRiskMerchantRule.NAME,
                RapidLocationChangeRule.NAME
        );
    }
}
