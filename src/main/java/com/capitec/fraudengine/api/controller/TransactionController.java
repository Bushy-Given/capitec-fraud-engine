package com.capitec.fraudengine.api.controller;

import com.capitec.fraudengine.api.dto.request.TransactionRequest;
import com.capitec.fraudengine.api.dto.response.FraudEvaluationResponse;
import com.capitec.fraudengine.api.dto.response.SubmitTransactionResponse;
import com.capitec.fraudengine.api.dto.response.TransactionResponse;
import com.capitec.fraudengine.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Transactions", description = "Submit and query financial transactions")
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @Operation(summary = "Submit a transaction for fraud evaluation",
            description = "Persists the transaction, runs all active fraud rules, and returns the risk score. " +
                    "If the score meets the alert threshold a FraudAlert is created and the transaction is marked FLAGGED.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Transaction processed"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "409", description = "Duplicate transaction reference")
    })
    @PostMapping
    public ResponseEntity<SubmitTransactionResponse> submitTransaction(
            @Valid @RequestBody TransactionRequest request) {
        SubmitTransactionResponse response = transactionService.submitTransaction(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "List all transactions", description = "Returns a paginated list of all transactions.")
    @GetMapping
    public Page<TransactionResponse> getAllTransactions(
            @PageableDefault(size = 20, sort = "timestamp") Pageable pageable) {
        return transactionService.getAllTransactions(pageable);
    }

    @Operation(summary = "Get a transaction by ID")
    @ApiResponse(responseCode = "404", description = "Transaction not found")
    @GetMapping("/{id}")
    public TransactionResponse getTransaction(@PathVariable UUID id) {
        return transactionService.getTransaction(id);
    }

    @Operation(summary = "Get a transaction by external reference")
    @GetMapping("/by-reference/{reference}")
    public TransactionResponse getTransactionByReference(@PathVariable String reference) {
        return transactionService.getTransactionByReference(reference);
    }

    @Operation(summary = "List transactions for a customer")
    @GetMapping("/customer/{customerId}")
    public Page<TransactionResponse> getTransactionsByCustomer(
            @PathVariable String customerId,
            @PageableDefault(size = 20, sort = "timestamp") Pageable pageable) {
        return transactionService.getTransactionsByCustomer(customerId, pageable);
    }

    @Operation(summary = "Re-run fraud analysis on an existing transaction",
            description = "Useful for testing rule changes against historical transactions. Does not update the stored status.")
    @GetMapping("/{id}/fraud-analysis")
    public FraudEvaluationResponse getFraudAnalysis(@PathVariable UUID id) {
        return transactionService.reEvaluateTransaction(id);
    }
}
