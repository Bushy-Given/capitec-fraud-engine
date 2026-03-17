package com.capitec.fraudengine.api.controller;

import com.capitec.fraudengine.api.dto.request.AlertStatusUpdateRequest;
import com.capitec.fraudengine.api.dto.response.AlertStatisticsResponse;
import com.capitec.fraudengine.api.dto.response.FraudAlertResponse;
import com.capitec.fraudengine.domain.enums.AlertStatus;
import com.capitec.fraudengine.domain.enums.RiskLevel;
import com.capitec.fraudengine.service.FraudAlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Fraud Alerts", description = "Manage and investigate flagged transaction alerts")
@RestController
@RequestMapping("/api/v1/fraud-alerts")
@RequiredArgsConstructor
public class FraudAlertController {

    private final FraudAlertService fraudAlertService;

    @Operation(summary = "List fraud alerts", description = "Paginated list of alerts. Filter by status and/or riskLevel.")
    @GetMapping
    public Page<FraudAlertResponse> getAlerts(
            @Parameter(description = "Filter by alert status") @RequestParam(required = false) AlertStatus status,
            @Parameter(description = "Filter by risk level") @RequestParam(required = false) RiskLevel riskLevel,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return fraudAlertService.getAlerts(status, riskLevel, pageable);
    }

    @Operation(summary = "Get alert statistics", description = "Total alerts, open alerts, alerts in last 24h, and breakdown by risk level.")
    @GetMapping("/statistics")
    public AlertStatisticsResponse getStatistics() {
        return fraudAlertService.getStatistics();
    }

    @Operation(summary = "Get a fraud alert by ID")
    @GetMapping("/{id}")
    public FraudAlertResponse getAlert(@PathVariable UUID id) {
        return fraudAlertService.getAlert(id);
    }

    @Operation(summary = "Get all alerts for a customer")
    @GetMapping("/customer/{customerId}")
    public List<FraudAlertResponse> getAlertsByCustomer(@PathVariable String customerId) {
        return fraudAlertService.getAlertsByCustomer(customerId);
    }

    @Operation(summary = "Update alert status",
            description = "Move an alert through its lifecycle: OPEN → INVESTIGATING → RESOLVED or FALSE_POSITIVE.")
    @PatchMapping("/{id}/status")
    public FraudAlertResponse updateAlertStatus(
            @PathVariable UUID id,
            @Valid @RequestBody AlertStatusUpdateRequest request) {
        return fraudAlertService.updateAlertStatus(id, request);
    }
}
