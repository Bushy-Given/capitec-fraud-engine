package com.capitec.fraudengine.service;

import com.capitec.fraudengine.api.dto.request.TransactionRequest;
import com.capitec.fraudengine.api.dto.response.FraudEvaluationResponse;
import com.capitec.fraudengine.api.dto.response.SubmitTransactionResponse;
import com.capitec.fraudengine.api.dto.response.TransactionResponse;
import com.capitec.fraudengine.domain.entity.FraudAlert;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.RiskLevel;
import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionStatus;
import com.capitec.fraudengine.domain.enums.TransactionType;
import com.capitec.fraudengine.engine.FraudEvaluation;
import com.capitec.fraudengine.engine.FraudRuleEngine;
import com.capitec.fraudengine.exception.DuplicateResourceException;
import com.capitec.fraudengine.exception.ResourceNotFoundException;
import com.capitec.fraudengine.repository.FraudAlertRepository;
import com.capitec.fraudengine.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock FraudAlertRepository fraudAlertRepository;
    @Mock FraudRuleEngine fraudRuleEngine;

    @InjectMocks
    TransactionService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "velocityWindowMinutes", 10);
        ReflectionTestUtils.setField(service, "locationWindowHours", 1);
    }

    // ─── submitTransaction ──────────────────────────────────────────────────

    @Test
    void submitTransaction_shouldPersistAndReturnProcessed_whenNotFlagged() {
        TransactionRequest request = buildRequest("TXN-001", "CUST-001", new BigDecimal("500.00"));
        Transaction saved = buildTransaction("TXN-001", "CUST-001", new BigDecimal("500.00"));
        FraudEvaluation cleanEval = buildEvaluation(0, RiskLevel.LOW, false);

        when(transactionRepository.existsByReference("TXN-001")).thenReturn(false);
        when(transactionRepository.save(any())).thenReturn(saved);
        when(transactionRepository.findRecentByCustomerId(any(), any())).thenReturn(Collections.emptyList());
        when(fraudRuleEngine.evaluate(any())).thenReturn(cleanEval);

        SubmitTransactionResponse response = service.submitTransaction(request);

        assertThat(response.flagged()).isFalse();
        assertThat(response.alertId()).isNull();
        assertThat(response.riskScore()).isZero();
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.LOW);
        verify(fraudAlertRepository, never()).save(any());
    }

    @Test
    void submitTransaction_shouldCreateAlertAndFlagTransaction_whenRuleTriggered() {
        TransactionRequest request = buildRequest("TXN-002", "CUST-002", new BigDecimal("75000.00"));
        Transaction saved = buildTransaction("TXN-002", "CUST-002", new BigDecimal("75000.00"));
        FraudEvaluation flaggedEval = buildEvaluation(40, RiskLevel.MEDIUM, true);
        FraudAlert savedAlert = FraudAlert.builder()
                .id(UUID.randomUUID())
                .transaction(saved)
                .riskScore(40)
                .riskLevel(RiskLevel.MEDIUM)
                .triggeredRules(List.of("LARGE_AMOUNT"))
                .reasons(List.of("Amount exceeds threshold"))
                .build();

        when(transactionRepository.existsByReference("TXN-002")).thenReturn(false);
        when(transactionRepository.save(any())).thenReturn(saved);
        when(transactionRepository.findRecentByCustomerId(any(), any())).thenReturn(Collections.emptyList());
        when(fraudRuleEngine.evaluate(any())).thenReturn(flaggedEval);
        when(fraudAlertRepository.save(any())).thenReturn(savedAlert);

        SubmitTransactionResponse response = service.submitTransaction(request);

        assertThat(response.flagged()).isTrue();
        assertThat(response.alertId()).isEqualTo(savedAlert.getId());
        assertThat(response.riskScore()).isEqualTo(40);
        assertThat(response.triggeredRules()).containsExactly("LARGE_AMOUNT");

        // Verify transaction was flagged on second save
        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, times(2)).save(txCaptor.capture());
        Transaction flaggedTx = txCaptor.getAllValues().get(1);
        assertThat(flaggedTx.getStatus()).isEqualTo(TransactionStatus.FLAGGED);
    }

    @Test
    void submitTransaction_shouldThrowDuplicateException_whenReferenceAlreadyExists() {
        TransactionRequest request = buildRequest("TXN-DUP", "CUST-001", new BigDecimal("100.00"));
        when(transactionRepository.existsByReference("TXN-DUP")).thenReturn(true);

        assertThatThrownBy(() -> service.submitTransaction(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("TXN-DUP");

        verify(transactionRepository, never()).save(any());
        verify(fraudRuleEngine, never()).evaluate(any());
    }

    @Test
    void submitTransaction_shouldDefaultCurrencyToZAR_whenCurrencyIsNull() {
        TransactionRequest request = new TransactionRequest(
                "TXN-003", "CUST-003", "ACC-003",
                new BigDecimal("200.00"), null, null, null, null,
                TransactionType.DEBIT, TransactionChannel.POS, "ZA", null,
                OffsetDateTime.now()
        );

        Transaction saved = buildTransaction("TXN-003", "CUST-003", new BigDecimal("200.00"));
        when(transactionRepository.existsByReference(any())).thenReturn(false);
        when(transactionRepository.save(any())).thenReturn(saved);
        when(transactionRepository.findRecentByCustomerId(any(), any())).thenReturn(Collections.emptyList());
        when(fraudRuleEngine.evaluate(any())).thenReturn(buildEvaluation(0, RiskLevel.LOW, false));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        service.submitTransaction(request);

        verify(transactionRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getCurrency()).isEqualTo("ZAR");
    }

    @Test
    void submitTransaction_shouldSetTransactionToProcessed_whenNotFlagged() {
        TransactionRequest request = buildRequest("TXN-004", "CUST-004", new BigDecimal("100.00"));
        Transaction saved = buildTransaction("TXN-004", "CUST-004", new BigDecimal("100.00"));

        when(transactionRepository.existsByReference(any())).thenReturn(false);
        when(transactionRepository.save(any())).thenReturn(saved);
        when(transactionRepository.findRecentByCustomerId(any(), any())).thenReturn(Collections.emptyList());
        when(fraudRuleEngine.evaluate(any())).thenReturn(buildEvaluation(0, RiskLevel.LOW, false));

        service.submitTransaction(request);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(1).getStatus()).isEqualTo(TransactionStatus.PROCESSED);
    }

    @Test
    void submitTransaction_shouldQueryMerchantHistory_whenMerchantIdPresent() {
        TransactionRequest request = new TransactionRequest(
                "TXN-005", "CUST-005", "ACC-005",
                new BigDecimal("300.00"), "ZAR", "MERCH-001", "Test Merchant", "RETAIL",
                TransactionType.DEBIT, TransactionChannel.POS, "ZA", null,
                OffsetDateTime.now()
        );
        Transaction saved = buildTransaction("TXN-005", "CUST-005", new BigDecimal("300.00"));
        saved.setMerchantId("MERCH-001");

        when(transactionRepository.existsByReference(any())).thenReturn(false);
        when(transactionRepository.save(any())).thenReturn(saved);
        when(transactionRepository.findRecentByCustomerId(any(), any())).thenReturn(Collections.emptyList());
        when(transactionRepository.findRecentByCustomerAndMerchant(any(), any(), any())).thenReturn(Collections.emptyList());
        when(fraudRuleEngine.evaluate(any())).thenReturn(buildEvaluation(0, RiskLevel.LOW, false));

        service.submitTransaction(request);

        verify(transactionRepository).findRecentByCustomerAndMerchant(
                eq("CUST-005"), eq("MERCH-001"), any());
    }

    // ─── getTransaction ─────────────────────────────────────────────────────

    @Test
    void getTransaction_shouldReturnResponse_whenFound() {
        UUID id = UUID.randomUUID();
        Transaction tx = buildTransaction("TXN-GET-001", "CUST-001", new BigDecimal("100.00"));
        tx.setId(id);

        when(transactionRepository.findById(id)).thenReturn(Optional.of(tx));

        TransactionResponse response = service.getTransaction(id);

        assertThat(response.reference()).isEqualTo("TXN-GET-001");
        assertThat(response.customerId()).isEqualTo("CUST-001");
    }

    @Test
    void getTransaction_shouldThrow_whenNotFound() {
        UUID id = UUID.randomUUID();
        when(transactionRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTransaction(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    // ─── getTransactionByReference ──────────────────────────────────────────

    @Test
    void getTransactionByReference_shouldReturnResponse_whenFound() {
        Transaction tx = buildTransaction("TXN-REF-001", "CUST-001", new BigDecimal("100.00"));
        when(transactionRepository.findByReference("TXN-REF-001")).thenReturn(Optional.of(tx));

        TransactionResponse response = service.getTransactionByReference("TXN-REF-001");

        assertThat(response.reference()).isEqualTo("TXN-REF-001");
    }

    @Test
    void getTransactionByReference_shouldThrow_whenNotFound() {
        when(transactionRepository.findByReference("UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTransactionByReference("UNKNOWN"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("UNKNOWN");
    }

    // ─── getAllTransactions ──────────────────────────────────────────────────

    @Test
    void getAllTransactions_shouldReturnPage() {
        Transaction tx = buildTransaction("TXN-PAGE-001", "CUST-001", new BigDecimal("100.00"));
        Page<Transaction> page = new PageImpl<>(List.of(tx));
        PageRequest pageable = PageRequest.of(0, 10);

        when(transactionRepository.findAll(pageable)).thenReturn(page);

        Page<TransactionResponse> result = service.getAllTransactions(pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).reference()).isEqualTo("TXN-PAGE-001");
    }

    // ─── reEvaluateTransaction ───────────────────────────────────────────────

    @Test
    void reEvaluateTransaction_shouldReturnFreshEvaluation() {
        UUID id = UUID.randomUUID();
        Transaction tx = buildTransaction("TXN-REVAL-001", "CUST-001", new BigDecimal("100.00"));
        tx.setId(id);
        FraudEvaluation eval = buildEvaluation(60, RiskLevel.HIGH, true);

        when(transactionRepository.findById(id)).thenReturn(Optional.of(tx));
        when(transactionRepository.findRecentByCustomerId(any(), any())).thenReturn(Collections.emptyList());
        when(fraudRuleEngine.evaluate(any())).thenReturn(eval);

        FraudEvaluationResponse response = service.reEvaluateTransaction(id);

        assertThat(response.totalRiskScore()).isEqualTo(60);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(response.flagged()).isTrue();
        assertThat(response.transactionId()).isEqualTo(id);
    }

    @Test
    void reEvaluateTransaction_shouldThrow_whenTransactionNotFound() {
        UUID id = UUID.randomUUID();
        when(transactionRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reEvaluateTransaction(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private TransactionRequest buildRequest(String ref, String customerId, BigDecimal amount) {
        return new TransactionRequest(
                ref, customerId, "ACC-001", amount, "ZAR",
                null, null, null,
                TransactionType.DEBIT, TransactionChannel.POS, "ZA", null,
                OffsetDateTime.now()
        );
    }

    private Transaction buildTransaction(String ref, String customerId, BigDecimal amount) {
        return Transaction.builder()
                .id(UUID.randomUUID())
                .reference(ref)
                .customerId(customerId)
                .accountNumber("ACC-001")
                .amount(amount)
                .currency("ZAR")
                .transactionType(TransactionType.DEBIT)
                .channel(TransactionChannel.POS)
                .countryCode("ZA")
                .timestamp(OffsetDateTime.now())
                .status(TransactionStatus.PENDING)
                .build();
    }

    private FraudEvaluation buildEvaluation(int score, RiskLevel level, boolean shouldFlag) {
        return new FraudEvaluation(score, level, shouldFlag, List.of(),
                shouldFlag ? List.of("LARGE_AMOUNT") : List.of(),
                shouldFlag ? List.of("Amount exceeds threshold") : List.of());
    }
}
