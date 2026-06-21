package com.telecom.campaign.domain.repository;

import com.telecom.campaign.domain.model.PurchaseRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseRecordRepository extends JpaRepository<PurchaseRecord, Long> {

    Optional<PurchaseRecord> findByCustomerId(String customerId);

    /** Used to skip duplicate rows during CSV import */
    boolean existsByCustomerIdAndPurchaseDate(String customerId, LocalDate purchaseDate);

    List<PurchaseRecord> findByStatus(String status);
}
