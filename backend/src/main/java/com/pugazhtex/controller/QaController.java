package com.pugazhtex.controller;

import com.pugazhtex.dto.QaDto.*;
import com.pugazhtex.service.QaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/qa")
@PreAuthorize("hasRole('ADMIN')")
public class QaController {

    private final QaService qaService;

    public QaController(QaService qaService) {
        this.qaService = qaService;
    }

    @GetMapping("/summary")
    public ResponseEntity<QaRunSummaryResponse> getSummary(@RequestParam(required = false) Long runId) {
        if (runId != null) {
            return ResponseEntity.ok(qaService.getRunSummary(runId));
        }
        return ResponseEntity.ok(qaService.getLatestSummary());
    }

    @GetMapping("/runs")
    public ResponseEntity<List<QaRunSummaryResponse>> listRuns() {
        return ResponseEntity.ok(qaService.listRuns());
    }

    @GetMapping("/results")
    public ResponseEntity<List<QaResultResponse>> getResults(
            @RequestParam(required = false) Long runId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(qaService.getResults(runId, status, category, priority, severity, search));
    }

    @PostMapping("/runs/ingest")
    public ResponseEntity<QaRunSummaryResponse> ingestRun(@Valid @RequestBody IngestRunRequest request) {
        return ResponseEntity.ok(qaService.ingestRun(request));
    }

    @PostMapping("/results/manual")
    public ResponseEntity<QaResultResponse> recordManualResult(@Valid @RequestBody ManualResultRequest request) {
        return ResponseEntity.ok(qaService.recordManualResult(request));
    }

    @GetMapping(value = "/export/csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) Long runId) {
        String csv = qaService.exportCsv(runId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"pugazhtex-qa-results.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
