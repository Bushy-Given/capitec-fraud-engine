package com.capitec.fraudengine.engine;

import com.capitec.fraudengine.config.FraudRuleProperties;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionType;
import com.capitec.fraudengine.engine.rules.RapidLocationChangeRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RapidLocationChangeRuleTest {

    private RapidLocationChangeRule rule;

    @BeforeEach
    void setUp() {
        FraudRuleProperties props = new FraudRuleProperties();
        props.getRapidLocationChange().setEnabled(true);
        props.getRapidLocationChange().setWindowHours(1);
        props.getRapidLocationChange().setRiskScore(60);
        rule = new RapidLocationChangeRule(props);
    }

    @Test
    void shouldNotTrigger_noLocationData() {
        Transaction tx = buildTx(null, OffsetDateTime.now());
        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(Collections.emptyList())
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        assertThat(rule.evaluate(context).triggered()).isFalse();
    }

    @Test
    void shouldNotTrigger_sameCountry() {
        Transaction tx = buildTx("ZA", OffsetDateTime.now());
        Transaction prior = buildTx("ZA", OffsetDateTime.now().minusMinutes(30));

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(List.of(prior))
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        assertThat(rule.evaluate(context).triggered()).isFalse();
    }

    @Test
    void shouldTrigger_differentCountryWithinWindow() {
        Transaction tx = buildTx("US", OffsetDateTime.now());
        Transaction prior = buildTx("ZA", OffsetDateTime.now().minusMinutes(45));

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(List.of(prior))
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        RuleResult result = rule.evaluate(context);

        assertThat(result.triggered()).isTrue();
        assertThat(result.riskScore()).isEqualTo(60);
        assertThat(result.reason()).contains("Impossible travel");
    }

    @Test
    void shouldNotTrigger_differentCountryOutsideWindow() {
        Transaction tx = buildTx("US", OffsetDateTime.now());
        Transaction prior = buildTx("ZA", OffsetDateTime.now().minusHours(2));

        EvaluationContext context = EvaluationContext.builder()
                .transaction(tx)
                .recentCustomerTransactions(List.of(prior))
                .recentMerchantTransactions(Collections.emptyList())
                .build();

        assertThat(rule.evaluate(context).triggered()).isFalse();
    }

    private Transaction buildTx(String countryCode, OffsetDateTime timestamp) {
        return Transaction.builder()
                .id(UUID.randomUUID())
                .reference("REF-" + UUID.randomUUID())
                .customerId("CUST-001")
                .accountNumber("ACC-001")
                .amount(new BigDecimal("100.00"))
                .currency("ZAR")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.ONLINE)
                .countryCode(countryCode)
                .timestamp(timestamp)
                .build();
    }
}
