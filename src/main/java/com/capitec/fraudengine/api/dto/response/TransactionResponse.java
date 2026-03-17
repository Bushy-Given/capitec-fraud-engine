package com.capitec.fraudengine.api.dto.response;

import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionStatus;
import com.capitec.fraudengine.domain.enums.TransactionType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        String reference,
        String customerId,
        String accountNumber,
        BigDecimal amount,
        String currency,
        String merchantId,
        String merchantName,
        String merchantCategory,
        TransactionType transactionType,
        TransactionChannel channel,
        String countryCode,
        TransactionStatus status,
        OffsetDateTime timestamp,
        OffsetDateTime createdAt
) {
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getReference(),
                tx.getCustomerId(),
                tx.getAccountNumber(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getMerchantId(),
                tx.getMerchantName(),
                tx.getMerchantCategory(),
                tx.getTransactionType(),
                tx.getChannel(),
                tx.getCountryCode(),
                tx.getStatus(),
                tx.getTimestamp(),
                tx.getCreatedAt()
        );
    }
}
