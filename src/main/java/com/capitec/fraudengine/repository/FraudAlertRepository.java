package com.capitec.fraudengine.repository;

import com.capitec.fraudengine.domain.entity.FraudAlert;
import com.capitec.fraudengine.domain.enums.AlertStatus;
import com.capitec.fraudengine.domain.enums.RiskLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {

    Optional<FraudAlert> findByTransactionId(UUID transactionId);

    Page<FraudAlert> findByStatus(AlertStatus status, Pageable pageable);

    Page<FraudAlert> findByRiskLevel(RiskLevel riskLevel, Pageable pageable);

    Page<FraudAlert> findByStatusAndRiskLevel(AlertStatus status, RiskLevel riskLevel, Pageable pageable);

    @Query("""
            SELECT fa FROM FraudAlert fa
            JOIN FETCH fa.transaction t
            WHERE t.customerId = :customerId
            ORDER BY fa.createdAt DESC
            """)
    List<FraudAlert> findByCustomerId(@Param("customerId") String customerId);

    @Query("""
            SELECT COUNT(fa) FROM FraudAlert fa WHERE fa.status = 'OPEN'
            """)
    long countOpenAlerts();

    @Query("""
            SELECT fa.riskLevel, COUNT(fa) FROM FraudAlert fa
            GROUP BY fa.riskLevel
            """)
    List<Object[]> countByRiskLevel();

    @Query("""
            SELECT COUNT(fa) FROM FraudAlert fa
            WHERE fa.createdAt >= :since
            """)
    long countSince(@Param("since") OffsetDateTime since);
}
