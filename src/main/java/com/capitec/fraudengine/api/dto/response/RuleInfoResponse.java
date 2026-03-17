package com.capitec.fraudengine.api.dto.response;

public record RuleInfoResponse(
        String name,
        boolean enabled
) {}
