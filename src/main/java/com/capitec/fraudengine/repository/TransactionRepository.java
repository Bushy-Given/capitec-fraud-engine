package com.capitec.fraudengine.repository;

import com.capitec.fraudengine.domain.entity.Transaction;
import com.capitec.fraudengine.domain.enums.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Optional<Transaction> findByReference(String reference);

    boolean existsByReference(String reference);

    Page<Transaction> findByCustomerId(String customerId, Pageable pageable);

    Page<Transaction> findByStatus(TransactionStatus status, Pageable pageable);

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.customerId = :customerId
              AND t.timestamp >= :since
            ORDER BY t.timestamp DESC
            """)
    List<Transaction> findRecentByCustomerId(
            @Param("customerId") String customerId,
            @Param("since") OffsetDateTime since
    );

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.customerId = :customerId
              AND t.merchantId = :merchantId
              AND t.timestamp >= :since
            ORDER BY t.timestamp DESC
            """)
    List<Transaction> findRecentByCustomerAndMerchant(
            @Param("customerId") String customerId,
            @Param("merchantId") String merchantId,
            @Param("since") OffsetDateTime since
    );

    @Query("""
            SELECT COUNT(t) FROM Transaction t
            WHERE t.customerId = :customerId
              AND t.timestamp >= :since
            """)
    long countByCustomerIdSince(
            @Param("customerId") String customerId,
            @Param("since") OffsetDateTime since
    );
}
