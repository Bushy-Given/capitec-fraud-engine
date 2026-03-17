package com.capitec.fraudengine.api.dto.response;

import com.capitec.fraudengine.domain.entity.FraudAlert;
import com.capitec.fraudengine.domain.enums.AlertStatus;
import com.capitec.fraudengine.domain.enums.RiskLevel;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record FraudAlertResponse(
        UUID id,
        UUID transactionId,
        String transactionReference,
        String customerId,
        int riskScore,
        RiskLevel riskLevel,
        AlertStatus status,
        List<String> triggeredRules,
        List<String> reasons,
        String notes,
        String resolvedBy,
        OffsetDateTime resolvedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static FraudAlertResponse from(FraudAlert alert) {
        return new FraudAlertResponse(
                alert.getId(),
                alert.getTransaction().getId(),
                alert.getTransaction().getReference(),
                alert.getTransaction().getCustomerId(),
                alert.getRiskScore(),
                alert.getRiskLevel(),
                alert.getStatus(),
                alert.getTriggeredRules(),
                alert.getReasons(),
                alert.getNotes(),
                alert.getResolvedBy(),
                alert.getResolvedAt(),
                alert.getCreatedAt(),
                alert.getUpdatedAt()
        );
    }
}
