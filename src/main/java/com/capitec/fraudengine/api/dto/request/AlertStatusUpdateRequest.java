package com.capitec.fraudengine.api.dto.request;

import com.capitec.fraudengine.domain.enums.AlertStatus;
import jakarta.validation.constraints.NotNull;

public record AlertStatusUpdateRequest(

        @NotNull(message = "Status is required")
        AlertStatus status,

        String notes,

        String resolvedBy
) {}
