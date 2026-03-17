package com.capitec.fraudengine.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@Data
@ConfigurationProperties(prefix = "fraud.rules")
public class FraudRuleProperties {

    private Velocity velocity = new Velocity();
    private LargeAmount largeAmount = new LargeAmount();
    private UnusualHours unusualHours = new UnusualHours();
    private DuplicateTransaction duplicateTransaction = new DuplicateTransaction();
    private HighRiskMerchant highRiskMerchant = new HighRiskMerchant();
    private RapidLocationChange rapidLocationChange = new RapidLocationChange();

    @Data
    public static class Velocity {
        private boolean enabled = true;
        private int maxTransactions = 5;
        private int windowMinutes = 10;
        private int riskScore = 40;
    }

    @Data
    public static class LargeAmount {
        private boolean enabled = true;
        private BigDecimal threshold = new BigDecimal("50000.00");
        private int riskScore = 40;
    }

    @Data
    public static class UnusualHours {
        private boolean enabled = true;
        private int startHour = 23;
        private int endHour = 5;
        private int riskScore = 20;
    }

    @Data
    public static class DuplicateTransaction {
        private boolean enabled = true;
        private int windowMinutes = 5;
        private int riskScore = 50;
    }

    @Data
    public static class HighRiskMerchant {
        private boolean enabled = true;
        private int riskScore = 40;
    }

    @Data
    public static class RapidLocationChange {
        private boolean enabled = true;
        private int windowHours = 1;
        private int riskScore = 60;
    }
}
