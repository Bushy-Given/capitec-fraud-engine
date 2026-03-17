package com.capitec.fraudengine.service;

import com.capitec.fraudengine.api.dto.request.AlertStatusUpdateRequest;
import com.capitec.fraudengine.api.dto.response.AlertStatisticsResponse;
import com.capitec.fraudengine.api.dto.response.FraudAlertResponse;
import com.capitec.fraudengine.domain.entity.FraudAlert;
import com.capitec.fraudengine.domain.enums.AlertStatus;
import com.capitec.fraudengine.domain.enums.RiskLevel;
import com.capitec.fraudengine.exception.ResourceNotFoundException;
import com.capitec.fraudengine.repository.FraudAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FraudAlertService {

    private final FraudAlertRepository fraudAlertRepository;

    @Transactional(readOnly = true)
    public Page<FraudAlertResponse> getAlerts(
            AlertStatus status, RiskLevel riskLevel, Pageable pageable) {

        if (status != null && riskLevel != null) {
            return fraudAlertRepository.findByStatusAndRiskLevel(status, riskLevel, pageable)
                    .map(FraudAlertResponse::from);
        } else if (status != null) {
            return fraudAlertRepository.findByStatus(status, pageable).map(FraudAlertResponse::from);
        } else if (riskLevel != null) {
            return fraudAlertRepository.findByRiskLevel(riskLevel, pageable).map(FraudAlertResponse::from);
        }
        return fraudAlertRepository.findAll(pageable).map(FraudAlertResponse::from);
    }

    @Transactional(readOnly = true)
    public FraudAlertResponse getAlert(UUID id) {
        return FraudAlertResponse.from(findAlertById(id));
    }

    @Transactional(readOnly = true)
    public List<FraudAlertResponse> getAlertsByCustomer(String customerId) {
        return fraudAlertRepository.findByCustomerId(customerId).stream()
                .map(FraudAlertResponse::from)
                .toList();
    }

    @Transactional
    public FraudAlertResponse updateAlertStatus(UUID id, AlertStatusUpdateRequest request) {
        FraudAlert alert = findAlertById(id);

        AlertStatus newStatus = request.status();
        alert.setStatus(newStatus);

        if (request.notes() != null) {
            alert.setNotes(request.notes());
        }

        if (newStatus == AlertStatus.RESOLVED || newStatus == AlertStatus.FALSE_POSITIVE) {
            alert.setResolvedAt(OffsetDateTime.now());
            alert.setResolvedBy(request.resolvedBy() != null ? request.resolvedBy() : "system");
        }

        FraudAlert saved = fraudAlertRepository.save(alert);
        log.info("Alert {} status updated to {}", id, newStatus);
        return FraudAlertResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public AlertStatisticsResponse getStatistics() {
        long total = fraudAlertRepository.count();
        long open = fraudAlertRepository.countOpenAlerts();
        long last24h = fraudAlertRepository.countSince(OffsetDateTime.now().minusHours(24));

        List<Object[]> byLevelRaw = fraudAlertRepository.countByRiskLevel();
        Map<String, Long> byLevel = new LinkedHashMap<>();
        for (RiskLevel level : RiskLevel.values()) {
            byLevel.put(level.name(), 0L);
        }
        for (Object[] row : byLevelRaw) {
            byLevel.put(((RiskLevel) row[0]).name(), (Long) row[1]);
        }

        return new AlertStatisticsResponse(total, open, last24h, byLevel);
    }

    private FraudAlert findAlertById(UUID id) {
        return fraudAlertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fraud alert not found: " + id));
    }
}
