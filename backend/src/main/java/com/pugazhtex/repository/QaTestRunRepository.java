package com.pugazhtex.repository;

import com.pugazhtex.model.QaTestRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QaTestRunRepository extends JpaRepository<QaTestRun, Long> {
    List<QaTestRun> findAllByOrderByCreatedAtDesc();
    Optional<QaTestRun> findTopByOrderByCreatedAtDesc();
    Optional<QaTestRun> findByRunReference(String runReference);
}
