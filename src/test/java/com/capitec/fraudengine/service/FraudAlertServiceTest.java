package com.capitec.fraudengine.service;

import com.capitec.fraudengine.api.dto.request.AlertStatusUpdateRequest;
import com.capitec.fraudengine.api.dto.response.AlertStatisticsResponse;
import com.capitec.fraudengine.api.dto.response.FraudAlertResponse;
import com.capitec.fraudengine.domain.entity.FraudAlert;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.AlertStatus;
import com.capitec.fraudengine.domain.enums.RiskLevel;
import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionStatus;
import com.capitec.fraudengine.domain.enums.TransactionType;
import com.capitec.fraudengine.exception.ResourceNotFoundException;
import com.capitec.fraudengine.repository.FraudAlertRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FraudAlertServiceTest {

    @Mock FraudAlertRepository fraudAlertRepository;

    @InjectMocks
    FraudAlertService service;

    // ─── getAlerts ───────────────────────────────────────────────────────────

    @Test
    void getAlerts_shouldUseFindAll_whenNoFilters() {
        Page<FraudAlert> page = new PageImpl<>(List.of(buildAlert(AlertStatus.OPEN, RiskLevel.HIGH)));
        when(fraudAlertRepository.findAll(any(PageRequest.class))).thenReturn(page);

        Page<FraudAlertResponse> result = service.getAlerts(null, null, PageRequest.of(0, 10));

        assertThat(result).hasSize(1);
        verify(fraudAlertRepository).findAll(any(PageRequest.class));
        verify(fraudAlertRepository, never()).findByStatus(any(), any());
        verify(fraudAlertRepository, never()).findByRiskLevel(any(), any());
    }

    @Test
    void getAlerts_shouldFilterByStatus_whenOnlyStatusProvided() {
        Page<FraudAlert> page = new PageImpl<>(List.of(buildAlert(AlertStatus.OPEN, RiskLevel.MEDIUM)));
        when(fraudAlertRepository.findByStatus(eq(AlertStatus.OPEN), any())).thenReturn(page);

        Page<FraudAlertResponse> result = service.getAlerts(AlertStatus.OPEN, null, PageRequest.of(0, 10));

        assertThat(result).hasSize(1);
        assertThat(result.getContent().get(0).status()).isEqualTo(AlertStatus.OPEN);
        verify(fraudAlertRepository).findByStatus(eq(AlertStatus.OPEN), any());
    }

    @Test
    void getAlerts_shouldFilterByRiskLevel_whenOnlyRiskLevelProvided() {
        Page<FraudAlert> page = new PageImpl<>(List.of(buildAlert(AlertStatus.OPEN, RiskLevel.CRITICAL)));
        when(fraudAlertRepository.findByRiskLevel(eq(RiskLevel.CRITICAL), any())).thenReturn(page);

        Page<FraudAlertResponse> result = service.getAlerts(null, RiskLevel.CRITICAL, PageRequest.of(0, 10));

        assertThat(result.getContent().get(0).riskLevel()).isEqualTo(RiskLevel.CRITICAL);
        verify(fraudAlertRepository).findByRiskLevel(eq(RiskLevel.CRITICAL), any());
    }

    @Test
    void getAlerts_shouldFilterByBoth_whenBothProvided() {
        Page<FraudAlert> page = new PageImpl<>(List.of(buildAlert(AlertStatus.INVESTIGATING, RiskLevel.HIGH)));
        when(fraudAlertRepository.findByStatusAndRiskLevel(
                eq(AlertStatus.INVESTIGATING), eq(RiskLevel.HIGH), any())).thenReturn(page);

        Page<FraudAlertResponse> result = service.getAlerts(
                AlertStatus.INVESTIGATING, RiskLevel.HIGH, PageRequest.of(0, 10));

        assertThat(result).hasSize(1);
        verify(fraudAlertRepository).findByStatusAndRiskLevel(
                eq(AlertStatus.INVESTIGATING), eq(RiskLevel.HIGH), any());
    }

    // ─── getAlert ────────────────────────────────────────────────────────────

    @Test
    void getAlert_shouldReturnResponse_whenFound() {
        UUID id = UUID.randomUUID();
        FraudAlert alert = buildAlert(AlertStatus.OPEN, RiskLevel.HIGH);
        alert.setId(id);

        when(fraudAlertRepository.findById(id)).thenReturn(Optional.of(alert));

        FraudAlertResponse response = service.getAlert(id);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.status()).isEqualTo(AlertStatus.OPEN);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    void getAlert_shouldThrow_whenNotFound() {
        UUID id = UUID.randomUUID();
        when(fraudAlertRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAlert(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    // ─── getAlertsByCustomer ─────────────────────────────────────────────────

    @Test
    void getAlertsByCustomer_shouldReturnAlerts() {
        FraudAlert alert = buildAlert(AlertStatus.OPEN, RiskLevel.MEDIUM);
        when(fraudAlertRepository.findByCustomerId("CUST-001")).thenReturn(List.of(alert));

        List<FraudAlertResponse> result = service.getAlertsByCustomer("CUST-001");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).customerId()).isEqualTo("CUST-001");
    }

    @Test
    void getAlertsByCustomer_shouldReturnEmptyList_whenNoAlerts() {
        when(fraudAlertRepository.findByCustomerId("CUST-NONE")).thenReturn(List.of());

        List<FraudAlertResponse> result = service.getAlertsByCustomer("CUST-NONE");

        assertThat(result).isEmpty();
    }

    // ─── updateAlertStatus ───────────────────────────────────────────────────

    @Test
    void updateAlertStatus_shouldUpdateStatus_toInvestigating() {
        UUID id = UUID.randomUUID();
        FraudAlert alert = buildAlert(AlertStatus.OPEN, RiskLevel.HIGH);
        alert.setId(id);

        when(fraudAlertRepository.findById(id)).thenReturn(Optional.of(alert));
        when(fraudAlertRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AlertStatusUpdateRequest request = new AlertStatusUpdateRequest(
                AlertStatus.INVESTIGATING, "Customer contacted", null);

        FraudAlertResponse response = service.updateAlertStatus(id, request);

        assertThat(response.status()).isEqualTo(AlertStatus.INVESTIGATING);
        assertThat(response.notes()).isEqualTo("Customer contacted");
        assertThat(response.resolvedAt()).isNull();
        assertThat(response.resolvedBy()).isNull();
    }

    @Test
    void updateAlertStatus_shouldSetResolvedFields_whenResolved() {
        UUID id = UUID.randomUUID();
        FraudAlert alert = buildAlert(AlertStatus.INVESTIGATING, RiskLevel.HIGH);
        alert.setId(id);

        when(fraudAlertRepository.findById(id)).thenReturn(Optional.of(alert));
        when(fraudAlertRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AlertStatusUpdateRequest request = new AlertStatusUpdateRequest(
                AlertStatus.RESOLVED, "Confirmed legitimate", "analyst@capitec.co.za");

        FraudAlertResponse response = service.updateAlertStatus(id, request);

        assertThat(response.status()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(response.resolvedBy()).isEqualTo("analyst@capitec.co.za");
        assertThat(response.resolvedAt()).isNotNull();
    }

    @Test
    void updateAlertStatus_shouldDefaultResolvedBy_toSystem_whenNotProvided() {
        UUID id = UUID.randomUUID();
        FraudAlert alert = buildAlert(AlertStatus.OPEN, RiskLevel.LOW);
        alert.setId(id);

        when(fraudAlertRepository.findById(id)).thenReturn(Optional.of(alert));
        when(fraudAlertRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AlertStatusUpdateRequest request = new AlertStatusUpdateRequest(
                AlertStatus.FALSE_POSITIVE, null, null);

        FraudAlertResponse response = service.updateAlertStatus(id, request);

        assertThat(response.resolvedBy()).isEqualTo("system");
        assertThat(response.resolvedAt()).isNotNull();
    }

    @Test
    void updateAlertStatus_shouldNotSetResolvedFields_whenStatusIsInvestigating() {
        UUID id = UUID.randomUUID();
        FraudAlert alert = buildAlert(AlertStatus.OPEN, RiskLevel.MEDIUM);
        alert.setId(id);

        when(fraudAlertRepository.findById(id)).thenReturn(Optional.of(alert));
        when(fraudAlertRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AlertStatusUpdateRequest request = new AlertStatusUpdateRequest(
                AlertStatus.INVESTIGATING, null, null);

        FraudAlertResponse response = service.updateAlertStatus(id, request);

        assertThat(response.resolvedAt()).isNull();
        assertThat(response.resolvedBy()).isNull();
    }

    @Test
    void updateAlertStatus_shouldThrow_whenAlertNotFound() {
        UUID id = UUID.randomUUID();
        when(fraudAlertRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateAlertStatus(id,
                new AlertStatusUpdateRequest(AlertStatus.RESOLVED, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(fraudAlertRepository, never()).save(any());
    }

    @Test
    void updateAlertStatus_shouldPersistChanges() {
        UUID id = UUID.randomUUID();
        FraudAlert alert = buildAlert(AlertStatus.OPEN, RiskLevel.HIGH);
        alert.setId(id);

        when(fraudAlertRepository.findById(id)).thenReturn(Optional.of(alert));
        when(fraudAlertRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.updateAlertStatus(id, new AlertStatusUpdateRequest(
                AlertStatus.INVESTIGATING, "Under review", null));

        ArgumentCaptor<FraudAlert> captor = ArgumentCaptor.forClass(FraudAlert.class);
        verify(fraudAlertRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(AlertStatus.INVESTIGATING);
        assertThat(captor.getValue().getNotes()).isEqualTo("Under review");
    }

    // ─── getStatistics ───────────────────────────────────────────────────────

    @Test
    void getStatistics_shouldReturnAggregatedCounts() {
        when(fraudAlertRepository.count()).thenReturn(10L);
        when(fraudAlertRepository.countOpenAlerts()).thenReturn(4L);
        when(fraudAlertRepository.countSince(any())).thenReturn(2L);
        when(fraudAlertRepository.countByRiskLevel()).thenReturn(List.of(
                new Object[]{RiskLevel.LOW, 3L},
                new Object[]{RiskLevel.HIGH, 7L}
        ));

        AlertStatisticsResponse stats = service.getStatistics();

        assertThat(stats.totalAlerts()).isEqualTo(10L);
        assertThat(stats.openAlerts()).isEqualTo(4L);
        assertThat(stats.alertsLast24Hours()).isEqualTo(2L);
        assertThat(stats.byRiskLevel()).containsEntry("LOW", 3L);
        assertThat(stats.byRiskLevel()).containsEntry("HIGH", 7L);
    }

    @Test
    void getStatistics_shouldDefaultUnrepresentedRiskLevels_toZero() {
        when(fraudAlertRepository.count()).thenReturn(1L);
        when(fraudAlertRepository.countOpenAlerts()).thenReturn(1L);
        when(fraudAlertRepository.countSince(any())).thenReturn(1L);
        when(fraudAlertRepository.countByRiskLevel()).thenReturn(List.of());

        AlertStatisticsResponse stats = service.getStatistics();

        assertThat(stats.byRiskLevel()).containsKey("LOW");
        assertThat(stats.byRiskLevel()).containsKey("MEDIUM");
        assertThat(stats.byRiskLevel()).containsKey("HIGH");
        assertThat(stats.byRiskLevel()).containsKey("CRITICAL");
        assertThat(stats.byRiskLevel().values()).allMatch(v -> v == 0L);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private FraudAlert buildAlert(AlertStatus status, RiskLevel riskLevel) {
        Transaction tx = Transaction.builder()
                .id(UUID.randomUUID())
                .reference("TXN-" + UUID.randomUUID())
                .customerId("CUST-001")
                .accountNumber("ACC-001")
                .amount(new BigDecimal("1000.00"))
                .currency("ZAR")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.ONLINE)
                .status(TransactionStatus.FLAGGED)
                .timestamp(OffsetDateTime.now())
                .build();

        return FraudAlert.builder()
                .id(UUID.randomUUID())
                .transaction(tx)
                .riskScore(50)
                .riskLevel(riskLevel)
                .status(status)
                .triggeredRules(List.of("LARGE_AMOUNT"))
                .reasons(List.of("Amount exceeds threshold"))
                .build();
    }
}
