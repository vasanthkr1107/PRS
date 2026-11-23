package com.pugazhtex.dto;

import com.pugazhtex.model.QaTestResult;
import com.pugazhtex.model.QaTestRun;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class QaDto {

    public static class QaRunSummaryResponse {
        private Long runId;
        private String runReference;
        private String suiteName;
        private String triggerType;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;
        private int passCount;
        private int failCount;
        private int blockedCount;
        private int notTestedCount;
        private int totalCount;
        private BigDecimal passPercentage;
        private BigDecimal coveragePercentage;
        private Map<String, CategoryBreakdown> categoryBreakdown;

        public QaRunSummaryResponse() {}

        public QaRunSummaryResponse(QaTestRun run, Map<String, CategoryBreakdown> breakdown) {
            this.runId = run.getId();
            this.runReference = run.getRunReference();
            this.suiteName = run.getSuiteName();
            this.triggerType = run.getTriggerType();
            this.startedAt = run.getStartedAt();
            this.completedAt = run.getCompletedAt();
            this.passCount = run.getPassCount();
            this.failCount = run.getFailCount();
            this.blockedCount = run.getBlockedCount();
            this.notTestedCount = run.getNotTestedCount();
            this.totalCount = run.getTotalCount();
            this.passPercentage = run.getPassPercentage();
            this.coveragePercentage = run.getCoveragePercentage();
            this.categoryBreakdown = breakdown;
        }

        public Long getRunId() { return runId; }
        public String getRunReference() { return runReference; }
        public String getSuiteName() { return suiteName; }
        public String getTriggerType() { return triggerType; }
        public LocalDateTime getStartedAt() { return startedAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public int getPassCount() { return passCount; }
        public int getFailCount() { return failCount; }
        public int getBlockedCount() { return blockedCount; }
        public int getNotTestedCount() { return notTestedCount; }
        public int getTotalCount() { return totalCount; }
        public BigDecimal getPassPercentage() { return passPercentage; }
        public BigDecimal getCoveragePercentage() { return coveragePercentage; }
        public Map<String, CategoryBreakdown> getCategoryBreakdown() { return categoryBreakdown; }
    }

    public static class CategoryBreakdown {
        private int pass;
        private int fail;
        private int blocked;
        private int notTested;
        private int total;

        public CategoryBreakdown() {}

        public void increment(String status) {
            total++;
            if ("PASS".equals(status)) pass++;
            else if ("FAIL".equals(status)) fail++;
            else if ("BLOCKED".equals(status)) blocked++;
            else notTested++;
        }

        public int getPass() { return pass; }
        public int getFail() { return fail; }
        public int getBlocked() { return blocked; }
        public int getNotTested() { return notTested; }
        public int getTotal() { return total; }
    }

    public static class QaResultResponse {
        private Long id;
        private Long runId;
        private String testId;
        private String name;
        private String category;
        private String priority;
        private String severity;
        private String testType;
        private String status;
        private Long durationMs;
        private String errorMessage;
        private String stackTrace;
        private String evidenceJson;
        private LocalDateTime createdAt;

        public QaResultResponse(QaTestResult r) {
            this.id = r.getId();
            this.runId = r.getTestRun().getId();
            this.testId = r.getTestId();
            this.name = r.getName();
            this.category = r.getCategory();
            this.priority = r.getPriority();
            this.severity = r.getSeverity();
            this.testType = r.getTestType();
            this.status = r.getStatus();
            this.durationMs = r.getDurationMs();
            this.errorMessage = r.getErrorMessage();
            this.stackTrace = r.getStackTrace();
            this.evidenceJson = r.getEvidenceJson();
            this.createdAt = r.getCreatedAt();
        }

        public Long getId() { return id; }
        public Long getRunId() { return runId; }
        public String getTestId() { return testId; }
        public String getName() { return name; }
        public String getCategory() { return category; }
        public String getPriority() { return priority; }
        public String getSeverity() { return severity; }
        public String getTestType() { return testType; }
        public String getStatus() { return status; }
        public Long getDurationMs() { return durationMs; }
        public String getErrorMessage() { return errorMessage; }
        public String getStackTrace() { return stackTrace; }
        public String getEvidenceJson() { return evidenceJson; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }

    public static class IngestRunRequest {
        private String runReference;
        private String suiteName;
        private String triggerType;

        @NotEmpty(message = "At least one test result is required")
        private List<ResultInput> results;

        public String getRunReference() { return runReference; }
        public void setRunReference(String runReference) { this.runReference = runReference; }

        public String getSuiteName() { return suiteName; }
        public void setSuiteName(String suiteName) { this.suiteName = suiteName; }

        public String getTriggerType() { return triggerType; }
        public void setTriggerType(String triggerType) { this.triggerType = triggerType; }

        public List<ResultInput> getResults() { return results; }
        public void setResults(List<ResultInput> results) { this.results = results; }
    }

    public static class ResultInput {
        @NotBlank
        private String testId;
        @NotBlank
        private String name;
        @NotBlank
        private String category;
        @NotBlank
        private String priority;
        @NotBlank
        private String severity;
        private String testType = "AUTOMATED";
        @NotBlank
        private String status;
        private Long durationMs = 0L;
        private String errorMessage;
        private String stackTrace;
        private String evidenceJson;

        public String getTestId() { return testId; }
        public void setTestId(String testId) { this.testId = testId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }
        public String getTestType() { return testType; }
        public void setTestType(String testType) { this.testType = testType; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Long getDurationMs() { return durationMs; }
        public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public String getStackTrace() { return stackTrace; }
        public void setStackTrace(String stackTrace) { this.stackTrace = stackTrace; }
        public String getEvidenceJson() { return evidenceJson; }
        public void setEvidenceJson(String evidenceJson) { this.evidenceJson = evidenceJson; }
    }

    public static class ManualResultRequest {
        private Long runId;
        @NotBlank(message = "Test ID is required")
        private String testId;
        @NotBlank(message = "Status is required (PASS, FAIL, BLOCKED, NOT_TESTED)")
        private String status;
        private String notes;
        private String evidence;

        public Long getRunId() { return runId; }
        public void setRunId(Long runId) { this.runId = runId; }
        public String getTestId() { return testId; }
        public void setTestId(String testId) { this.testId = testId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public String getEvidence() { return evidence; }
        public void setEvidence(String evidence) { this.evidence = evidence; }
    }
}
