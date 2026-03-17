package com.capitec.fraudengine.service;

import com.capitec.fraudengine.api.dto.request.TransactionRequest;
import com.capitec.fraudengine.api.dto.response.FraudEvaluationResponse;
import com.capitec.fraudengine.api.dto.response.SubmitTransactionResponse;
import com.capitec.fraudengine.api.dto.response.TransactionResponse;
import com.capitec.fraudengine.domain.entity.FraudAlert;
import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.RiskLevel;
import com.capitec.fraudengine.domain.enums.TransactionStatus;
import com.capitec.fraudengine.engine.EvaluationContext;
import com.capitec.fraudengine.engine.FraudEvaluation;
import com.capitec.fraudengine.engine.FraudRuleEngine;
import com.capitec.fraudengine.exception.DuplicateResourceException;
import com.capitec.fraudengine.exception.ResourceNotFoundException;
import com.capitec.fraudengine.repository.FraudAlertRepository;
import com.capitec.fraudengine.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final FraudRuleEngine fraudRuleEngine;

    @Value("${fraud.rules.velocity.window-minutes:10}")
    private int velocityWindowMinutes;

    @Value("${fraud.rules.rapid-location-change.window-hours:1}")
    private int locationWindowHours;

    @Transactional
    public SubmitTransactionResponse submitTransaction(TransactionRequest request) {
        if (transactionRepository.existsByReference(request.reference())) {
            throw new DuplicateResourceException(
                    "Transaction with reference '" + request.reference() + "' already exists");
        }

        Transaction transaction = Transaction.builder()
                .reference(request.reference())
                .customerId(request.customerId())
                .accountNumber(request.accountNumber())
                .amount(request.amount())
                .currency(request.currency() != null ? request.currency() : "ZAR")
                .merchantId(request.merchantId())
                .merchantName(request.merchantName())
                .merchantCategory(request.merchantCategory())
                .transactionType(request.transactionType())
                .channel(request.channel())
                .countryCode(request.countryCode())
                .ipAddress(request.ipAddress())
                .timestamp(request.timestamp())
                .build();

        transaction = transactionRepository.save(transaction);

        EvaluationContext context = buildContext(transaction);
        FraudEvaluation evaluation = fraudRuleEngine.evaluate(context);

        UUID alertId = null;
        if (evaluation.shouldFlag()) {
            FraudAlert alert = FraudAlert.builder()
                    .transaction(transaction)
                    .riskScore(evaluation.totalRiskScore())
                    .riskLevel(evaluation.riskLevel())
                    .triggeredRules(evaluation.triggeredRuleNames())
                    .reasons(evaluation.reasons())
                    .build();

            alert = fraudAlertRepository.save(alert);
            alertId = alert.getId();

            transaction.setStatus(TransactionStatus.FLAGGED);
            transaction = transactionRepository.save(transaction);

            log.warn("Transaction {} flagged — score={} level={}",
                    transaction.getReference(), evaluation.totalRiskScore(), evaluation.riskLevel());
        } else {
            transaction.setStatus(TransactionStatus.PROCESSED);
            transactionRepository.save(transaction);
        }

        return new SubmitTransactionResponse(
                TransactionResponse.from(transaction),
                evaluation.totalRiskScore(),
                evaluation.riskLevel(),
                evaluation.shouldFlag(),
                alertId,
                evaluation.triggeredRuleNames(),
                evaluation.reasons()
        );
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(UUID id) {
        return TransactionResponse.from(findTransactionById(id));
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransactionByReference(String reference) {
        return transactionRepository.findByReference(reference)
                .map(TransactionResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction not found with reference: " + reference));
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getAllTransactions(Pageable pageable) {
        return transactionRepository.findAll(pageable).map(TransactionResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionsByCustomer(String customerId, Pageable pageable) {
        return transactionRepository.findByCustomerId(customerId, pageable)
                .map(TransactionResponse::from);
    }

    @Transactional(readOnly = true)
    public FraudEvaluationResponse reEvaluateTransaction(UUID id) {
        Transaction transaction = findTransactionById(id);
        EvaluationContext context = buildContext(transaction);
        FraudEvaluation evaluation = fraudRuleEngine.evaluate(context);
        return FraudEvaluationResponse.from(transaction.getId(), transaction.getReference(), evaluation);
    }

    private Transaction findTransactionById(UUID id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + id));
    }

    private EvaluationContext buildContext(Transaction transaction) {
        OffsetDateTime velocityWindowStart = transaction.getTimestamp()
                .minusMinutes(velocityWindowMinutes);

        List<Transaction> recentCustomer = transactionRepository
                .findRecentByCustomerId(transaction.getCustomerId(), velocityWindowStart);

        List<Transaction> recentMerchant = transaction.getMerchantId() != null
                ? transactionRepository.findRecentByCustomerAndMerchant(
                        transaction.getCustomerId(),
                        transaction.getMerchantId(),
                        transaction.getTimestamp().minusMinutes(velocityWindowMinutes))
                : List.of();

        return EvaluationContext.builder()
                .transaction(transaction)
                .recentCustomerTransactions(recentCustomer)
                .recentMerchantTransactions(recentMerchant)
                .build();
    }
}
