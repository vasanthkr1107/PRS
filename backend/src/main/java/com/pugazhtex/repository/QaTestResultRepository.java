package com.pugazhtex.repository;

import com.pugazhtex.model.QaTestResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QaTestResultRepository extends JpaRepository<QaTestResult, Long> {
    List<QaTestResult> findByTestRun_IdOrderByTestIdAsc(Long runId);
    Optional<QaTestResult> findByTestRun_IdAndTestId(Long runId, String testId);
}
