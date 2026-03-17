package com.capitec.fraudengine.api.dto.request;

import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransactionRequest(

        @NotBlank(message = "Reference is required")
        @Size(max = 64, message = "Reference must not exceed 64 characters")
        String reference,

        @NotBlank(message = "Customer ID is required")
        @Size(max = 64, message = "Customer ID must not exceed 64 characters")
        String customerId,

        @NotBlank(message = "Account number is required")
        @Size(max = 32, message = "Account number must not exceed 32 characters")
        String accountNumber,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        @Digits(integer = 17, fraction = 2, message = "Amount must have at most 17 integer digits and 2 decimal places")
        BigDecimal amount,

        @Size(min = 3, max = 3, message = "Currency must be a 3-character ISO code")
        String currency,

        @Size(max = 64, message = "Merchant ID must not exceed 64 characters")
        String merchantId,

        @Size(max = 255, message = "Merchant name must not exceed 255 characters")
        String merchantName,

        @Size(max = 64, message = "Merchant category must not exceed 64 characters")
        String merchantCategory,

        @NotNull(message = "Transaction type is required")
        TransactionType transactionType,

        @NotNull(message = "Channel is required")
        TransactionChannel channel,

        @Size(min = 2, max = 3, message = "Country code must be 2-3 characters")
        String countryCode,

        String ipAddress,

        @NotNull(message = "Timestamp is required")
        OffsetDateTime timestamp
) {}
