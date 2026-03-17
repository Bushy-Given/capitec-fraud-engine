package com.capitec.fraudengine.engine;

import com.capitec.fraudengine.domain.entity.Transaction;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Context passed to each rule during evaluation.
 * Includes recent transaction history loaded once per evaluation cycle
 * to avoid N+1 database queries inside individual rules.
 */
@Getter
@Builder
public class EvaluationContext {

    /** The transaction under evaluation */
    private final Transaction transaction;

    /** Recent transactions for the same customer, ordered newest-first */
    private final List<Transaction> recentCustomerTransactions;

    /** All transactions for the same customer+merchant in the deduplication window */
    private final List<Transaction> recentMerchantTransactions;
}
