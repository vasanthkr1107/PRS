package com.pugazhtex.service;

import com.pugazhtex.dto.QaDto.*;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.QaTestResult;
import com.pugazhtex.model.QaTestRun;
import com.pugazhtex.repository.QaTestResultRepository;
import com.pugazhtex.repository.QaTestRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class QaService {

    private static final Set<String> VALID_STATUSES = Set.of("PASS", "FAIL", "BLOCKED", "NOT_TESTED");
    private static final Pattern BEARER_PATTERN = Pattern.compile("Bearer\\s+[A-Za-z0-9\\-_\\.]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern SECRET_JSON_PATTERN = Pattern.compile("\"(password|token|secret|apiKey|api_key)\"\\s*:\\s*\"[^\"]*\"", Pattern.CASE_INSENSITIVE);

    private final QaTestRunRepository runRepository;
    private final QaTestResultRepository resultRepository;

    public QaService(QaTestRunRepository runRepository, QaTestResultRepository resultRepository) {
        this.runRepository = runRepository;
        this.resultRepository = resultRepository;
    }

    @Transactional(readOnly = true)
    public QaRunSummaryResponse getLatestSummary() {
        Optional<QaTestRun> latestOpt = runRepository.findTopByOrderByCreatedAtDesc();
        if (latestOpt.isEmpty()) {
            QaTestRun emptyRun = new QaTestRun();
            emptyRun.setRunReference("NO-RUNS-YET");
            emptyRun.setSuiteName("No test runs recorded yet");
            return new QaRunSummaryResponse(emptyRun, Collections.emptyMap());
        }
        return buildSummary(latestOpt.get());
    }

    @Transactional(readOnly = true)
    public QaRunSummaryResponse getRunSummary(Long runId) {
        QaTestRun run = runRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("QA Test Run", "ID", runId));
        return buildSummary(run);
    }

    @Transactional(readOnly = true)
    public List<QaRunSummaryResponse> listRuns() {
        return runRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(r -> new QaRunSummaryResponse(r, Collections.emptyMap()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<QaResultResponse> getResults(Long runId, String status, String category, String priority, String severity, String search) {
        QaTestRun run;
        if (runId != null) {
            run = runRepository.findById(runId)
                    .orElseThrow(() -> new ResourceNotFoundException("QA Test Run", "ID", runId));
        } else {
            Optional<QaTestRun> latest = runRepository.findTopByOrderByCreatedAtDesc();
            if (latest.isEmpty()) return Collections.emptyList();
            run = latest.get();
        }

        List<QaTestResult> all = resultRepository.findByTestRun_IdOrderByTestIdAsc(run.getId());
        String q = (search != null && !search.isBlank()) ? search.trim().toLowerCase(Locale.ROOT) : null;

        return all.stream()
                .filter(r -> status == null || status.isBlank() || "ALL".equalsIgnoreCase(status) || r.getStatus().equalsIgnoreCase(status))
                .filter(r -> category == null || category.isBlank() || "ALL".equalsIgnoreCase(category) || r.getCategory().equalsIgnoreCase(category))
                .filter(r -> priority == null || priority.isBlank() || "ALL".equalsIgnoreCase(priority) || r.getPriority().equalsIgnoreCase(priority))
                .filter(r -> severity == null || severity.isBlank() || "ALL".equalsIgnoreCase(severity) || r.getSeverity().equalsIgnoreCase(severity))
                .filter(r -> q == null
                        || r.getTestId().toLowerCase(Locale.ROOT).contains(q)
                        || r.getName().toLowerCase(Locale.ROOT).contains(q)
                        || (r.getErrorMessage() != null && r.getErrorMessage().toLowerCase(Locale.ROOT).contains(q)))
                .map(QaResultResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public QaRunSummaryResponse ingestRun(IngestRunRequest req) {
        QaTestRun run = new QaTestRun();
        String ref = (req.getRunReference() != null && !req.getRunReference().isBlank())
                ? req.getRunReference().trim()
                : "QA-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        run.setRunReference(ref);
        run.setSuiteName(req.getSuiteName() != null && !req.getSuiteName().isBlank() ? req.getSuiteName().trim() : "Master End-to-End Suite");
        run.setTriggerType(req.getTriggerType() != null && !req.getTriggerType().isBlank() ? req.getTriggerType().trim() : "AUTOMATED");
        run.setStartedAt(LocalDateTime.now());
        run.setCompletedAt(LocalDateTime.now());

        QaTestRun savedRun = runRepository.save(run);

        List<QaTestResult> entities = new ArrayList<>();
        for (ResultInput input : req.getResults()) {
            String normalizedStatus = normalizeStatus(input.getStatus());
            QaTestResult entity = new QaTestResult();
            entity.setTestRun(savedRun);
            entity.setTestId(input.getTestId().trim());
            entity.setName(input.getName().trim());
            entity.setCategory(input.getCategory().trim().toUpperCase(Locale.ROOT));
            entity.setPriority(input.getPriority().trim().toUpperCase(Locale.ROOT));
            entity.setSeverity(input.getSeverity().trim().toUpperCase(Locale.ROOT));
            entity.setTestType(input.getTestType() != null ? input.getTestType().trim().toUpperCase(Locale.ROOT) : "AUTOMATED");
            entity.setStatus(normalizedStatus);
            entity.setDurationMs(input.getDurationMs() != null ? input.getDurationMs() : 0L);
            entity.setErrorMessage(redactSecrets(input.getErrorMessage()));
            entity.setStackTrace(redactSecrets(input.getStackTrace()));
            entity.setEvidenceJson(redactSecrets(input.getEvidenceJson()));
            entities.add(entity);
        }

        resultRepository.saveAll(entities);
        recalculateCounts(savedRun, entities);
        runRepository.save(savedRun);

        return buildSummary(savedRun);
    }

    @Transactional
    public QaResultResponse recordManualResult(ManualResultRequest req) {
        String normalizedStatus = normalizeStatus(req.getStatus());
        QaTestRun run;
        if (req.getRunId() != null) {
            run = runRepository.findById(req.getRunId())
                    .orElseThrow(() -> new ResourceNotFoundException("QA Test Run", "ID", req.getRunId()));
        } else {
            run = runRepository.findTopByOrderByCreatedAtDesc()
                    .orElseThrow(() -> new ResourceNotFoundException("No QA test run exists yet. Execute the automated runner first."));
        }

        QaTestResult result = resultRepository.findByTestRun_IdAndTestId(run.getId(), req.getTestId().trim())
                .orElseThrow(() -> new ResourceNotFoundException("QA Test Result", "testId", req.getTestId()));

        result.setStatus(normalizedStatus);
        result.setTestType("MANUAL");
        if (req.getNotes() != null) {
            result.setErrorMessage(redactSecrets(req.getNotes()));
        }
        if (req.getEvidence() != null) {
            result.setEvidenceJson(redactSecrets(req.getEvidence()));
        }
        QaTestResult saved = resultRepository.save(result);

        List<QaTestResult> allResults = resultRepository.findByTestRun_IdOrderByTestIdAsc(run.getId());
        recalculateCounts(run, allResults);
        runRepository.save(run);

        return new QaResultResponse(saved);
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long runId) {
        List<QaResultResponse> results = getResults(runId, null, null, null, null, null);
        StringBuilder sb = new StringBuilder();
        sb.append("Test ID,Name,Category,Priority,Severity,Type,Status,Duration (ms),Error / Details\n");
        for (QaResultResponse r : results) {
            sb.append(csvEscape(r.getTestId())).append(',')
              .append(csvEscape(r.getName())).append(',')
              .append(csvEscape(r.getCategory())).append(',')
              .append(csvEscape(r.getPriority())).append(',')
              .append(csvEscape(r.getSeverity())).append(',')
              .append(csvEscape(r.getTestType())).append(',')
              .append(csvEscape(r.getStatus())).append(',')
              .append(r.getDurationMs()).append(',')
              .append(csvEscape(r.getErrorMessage() != null ? r.getErrorMessage() : "")).append('\n');
        }
        return sb.toString();
    }

    private QaRunSummaryResponse buildSummary(QaTestRun run) {
        List<QaTestResult> results = resultRepository.findByTestRun_IdOrderByTestIdAsc(run.getId());
        Map<String, CategoryBreakdown> breakdown = new LinkedHashMap<>();
        for (QaTestResult r : results) {
            breakdown.computeIfAbsent(r.getCategory(), k -> new CategoryBreakdown()).increment(r.getStatus());
        }
        return new QaRunSummaryResponse(run, breakdown);
    }

    private void recalculateCounts(QaTestRun run, List<QaTestResult> results) {
        int pass = 0, fail = 0, blocked = 0, notTested = 0;
        for (QaTestResult r : results) {
            switch (r.getStatus()) {
                case "PASS" -> pass++;
                case "FAIL" -> fail++;
                case "BLOCKED" -> blocked++;
                default -> notTested++;
            }
        }
        int total = results.size();
        int executed = pass + fail;

        BigDecimal passPct = executed > 0
                ? BigDecimal.valueOf(pass * 100.0 / executed).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal covPct = total > 0
                ? BigDecimal.valueOf(executed * 100.0 / total).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        run.setPassCount(pass);
        run.setFailCount(fail);
        run.setBlockedCount(blocked);
        run.setNotTestedCount(notTested);
        run.setTotalCount(total);
        run.setPassPercentage(passPct);
        run.setCoveragePercentage(covPct);
    }

    private String normalizeStatus(String status) {
        if (status == null) throw new IllegalArgumentException("Status is required");
        String norm = status.trim().toUpperCase(Locale.ROOT).replace(" ", "_");
        if (!VALID_STATUSES.contains(norm)) {
            throw new IllegalArgumentException("Invalid QA status '" + status + "'. Allowed: " + VALID_STATUSES);
        }
        return norm;
    }

    private String redactSecrets(String raw) {
        if (raw == null) return null;
        String step1 = BEARER_PATTERN.matcher(raw).replaceAll("Bearer [REDACTED]");
        return SECRET_JSON_PATTERN.matcher(step1).replaceAll("\"$1\":\"[REDACTED]\"");
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ");
        return "\"" + escaped + "\"";
    }
}
