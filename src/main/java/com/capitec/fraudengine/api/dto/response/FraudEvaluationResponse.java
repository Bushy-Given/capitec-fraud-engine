package com.capitec.fraudengine.api.dto.response;

import com.capitec.fraudengine.domain.enums.RiskLevel;
import com.capitec.fraudengine.engine.FraudEvaluation;

import java.util.List;
import java.util.UUID;

public record FraudEvaluationResponse(
        UUID transactionId,
        String transactionReference,
        int totalRiskScore,
        RiskLevel riskLevel,
        boolean flagged,
        List<String> triggeredRules,
        List<String> reasons
) {
    public static FraudEvaluationResponse from(UUID txId, String txRef, FraudEvaluation evaluation) {
        return new FraudEvaluationResponse(
                txId,
                txRef,
                evaluation.totalRiskScore(),
                evaluation.riskLevel(),
                evaluation.shouldFlag(),
                evaluation.triggeredRuleNames(),
                evaluation.reasons()
        );
    }
}
