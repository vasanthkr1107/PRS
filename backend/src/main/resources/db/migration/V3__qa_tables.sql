-- Flyway Migration V3: QA Test Runs and Test Results Tables for Admin QA Dashboard

CREATE TABLE IF NOT EXISTS qa_test_runs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_reference VARCHAR(64) NOT NULL UNIQUE,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    pass_count INT NOT NULL DEFAULT 0,
    fail_count INT NOT NULL DEFAULT 0,
    blocked_count INT NOT NULL DEFAULT 0,
    not_tested_count INT NOT NULL DEFAULT 0,
    total_count INT NOT NULL DEFAULT 0,
    pass_percentage DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    coverage_percentage DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    suite_name VARCHAR(100) NOT NULL DEFAULT 'Master End-to-End Suite',
    trigger_type VARCHAR(30) NOT NULL DEFAULT 'AUTOMATED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS qa_test_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_id BIGINT NOT NULL,
    test_id VARCHAR(50) NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL,
    priority VARCHAR(10) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    test_type VARCHAR(20) NOT NULL DEFAULT 'AUTOMATED',
    status VARCHAR(20) NOT NULL,
    duration_ms BIGINT NOT NULL DEFAULT 0,
    error_message TEXT NULL,
    stack_trace TEXT NULL,
    evidence_json LONGTEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_qa_results_run FOREIGN KEY (run_id) REFERENCES qa_test_runs(id) ON DELETE CASCADE,
    INDEX idx_qa_results_run_id (run_id),
    INDEX idx_qa_results_test_id (test_id),
    INDEX idx_qa_results_status (status),
    INDEX idx_qa_results_priority (priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
