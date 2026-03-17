package com.capitec.fraudengine.engine;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionType;
import com.capitec.fraudengine.engine.rules.VelocityRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class VelocityRuleTest {

    private VelocityRule rule;

    @BeforeEach
    void setUp() {
        FraudRuleProperties props = new FraudRuleProperties();
        props.getVelocity().setEnabled(true);
        props.getVelocity().setMaxTransactions(3);
        props.getVelocity().setWindowMinutes(10);
        props.getVelocity().setRiskScore(40);
        rule = new VelocityRule(props);
    }

    @Test
    void shouldNotTrigger_whenBelowVelocityThreshold() {
        Transaction tx = buildTx("CUST-001", OffsetDateTime.now());
        List<Transaction> recent = List.of(
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(3)),
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(6))
        );

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(recent)
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        RuleResult result = rule.evaluate(context);

        assertThat(result.triggered()).isFalse();
        assertThat(result.riskScore()).isZero();
    }

    @Test
    void shouldTrigger_whenAtOrAboveVelocityThreshold() {
        Transaction tx = buildTx("CUST-001", OffsetDateTime.now());
        List<Transaction> recent = List.of(
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(2)),
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(4)),
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(7))
        );

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(recent)
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        RuleResult result = rule.evaluate(context);

        assertThat(result.triggered()).isTrue();
        assertThat(result.riskScore()).isEqualTo(40);
        assertThat(result.ruleName()).isEqualTo(VelocityRule.NAME);
    }

    @Test
    void shouldNotTrigger_whenTransactionsAreOutsideWindow() {
        Transaction tx = buildTx("CUST-001", OffsetDateTime.now());
        List<Transaction> recent = List.of(
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(15)),
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(20)),
                buildTx("CUST-001", OffsetDateTime.now().minusMinutes(25))
        );

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(recent)
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        RuleResult result = rule.evaluate(context);

        assertThat(result.triggered()).isFalse();
    }

    @Test
    void shouldNotTrigger_whenDisabled() {
        FraudRuleProperties props = new FraudRuleProperties();
        props.getVelocity().setEnabled(false);
        VelocityRule disabledRule = new VelocityRule(props);

        assertThat(disabledRule.isEnabled()).isFalse();
    }

    private Transaction buildTx(String customerId, OffsetDateTime timestamp) {
        return Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-" + UUID.randomUUID())
                .customerId(customerId)
                .accountNumber("ACC-001")
                .amount(new BigDecimal("100.00"))
                .currency("ZAR")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.ONLINE)
                .timestamp(timestamp)
                .build();
    }
}
