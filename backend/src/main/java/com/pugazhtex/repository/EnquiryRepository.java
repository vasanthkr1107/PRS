package com.pugazhtex.repository;

import com.pugazhtex.model.Enquiry;
import com.pugazhtex.model.EnquiryStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EnquiryRepository extends JpaRepository<Enquiry, Long> {
    Optional<Enquiry> findByEnquiryReference(String enquiryReference);

    @EntityGraph(attributePaths = {"user", "product"})
    Page<Enquiry> findByUser_IdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "product"})
    Page<Enquiry> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"user", "product"})
    Page<Enquiry> findByStatusOrderByCreatedAtDesc(EnquiryStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "product"})
    List<Enquiry> findTop5ByOrderByCreatedAtDesc();

    @Query("SELECT DISTINCT e FROM Enquiry e LEFT JOIN FETCH e.user LEFT JOIN FETCH e.product LEFT JOIN FETCH e.messages WHERE e.id = :id")
    Optional<Enquiry> findDetailById(@Param("id") Long id);

    List<Enquiry> findByUser_IdOrderByCreatedAtDesc(Long userId);
    List<Enquiry> findAllByOrderByCreatedAtDesc();
    List<Enquiry> findByStatusOrderByCreatedAtDesc(EnquiryStatus status);
    long countByStatus(EnquiryStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Enquiry e WHERE e.id = :id")
    Optional<Enquiry> findByIdWithLock(@Param("id") Long id);

    /**
     * Atomically closes only REPLIED enquiries whose latest admin reply is older than or equal to cutoff.
     * Safe under concurrent execution and immune to stale-close races if a customer follow-up already changed status to NEW.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Enquiry e SET e.status = com.pugazhtex.model.EnquiryStatus.CLOSED, e.closedAt = :now " +
           "WHERE e.status = com.pugazhtex.model.EnquiryStatus.REPLIED " +
           "AND e.lastAdminReplyAt IS NOT NULL " +
           "AND e.lastAdminReplyAt <= :cutoff")
    int closeExpiredRepliedEnquiries(@Param("cutoff") LocalDateTime cutoff, @Param("now") LocalDateTime now);
}
