package com.capitec.fraudengine.api.dto.response;

import com.capitec.fraudengine.domain.enums.RiskLevel;

import java.util.List;
import java.util.UUID;

public record SubmitTransactionResponse(
        TransactionResponse transaction,
        int riskScore,
        RiskLevel riskLevel,
        boolean flagged,
        UUID alertId,
        List<String> triggeredRules,
        List<String> reasons
) {}
