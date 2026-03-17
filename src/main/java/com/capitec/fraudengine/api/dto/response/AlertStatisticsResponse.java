package com.capitec.fraudengine.api.dto.response;

import java.util.Map;

public record AlertStatisticsResponse(
        long totalAlerts,
        long openAlerts,
        long alertsLast24Hours,
        Map<String, Long> byRiskLevel
) {}
