# Pugazh Tex — End-to-End QA Audit Report (QA-20261123-091713)

**Generated:** 2026-11-23 09:17:16 +05:30  
**Isolated Test DB:** `pugazhtex_test`  
**Production DB Touched for Tests:** NO (Hard Guard Active)

## Summary Metrics

| Metric | Value |
|---|---|
| **PASS** | 97 |
| **FAIL** | 0 |
| **BLOCKED** | 4 |
| **NOT TESTED** | 21 |
| **TOTAL CATALOG** | 122 |
| **Pass %** (PASS / (PASS + FAIL)) | **100%** |
| **Coverage %** ((PASS + FAIL) / Total) | **79.51%** |

## Detailed Test Results

| ID | Category | Priority | Severity | Status | Duration (ms) | Details |
|---|---|---|---|---|---:|---|
| AUTH-001 | AUTH | P0 | CRITICAL | **PASS** | 130 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-002 | AUTH | P0 | HIGH | **PASS** | 32 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-003 | AUTH | P0 | HIGH | **PASS** | 12 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-004 | AUTH | P0 | HIGH | **PASS** | 8 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-005 | AUTH | P0 | HIGH | **PASS** | 27 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-006 | AUTH | P0 | CRITICAL | **PASS** | 132 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-007 | AUTH | P0 | HIGH | **PASS** | 142 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-008 | AUTH | P0 | CRITICAL | **PASS** | 135 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-009 | AUTH | P0 | CRITICAL | **PASS** | 377 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-010 | AUTH | P0 | HIGH | **PASS** | 252 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-011 | AUTH | P0 | CRITICAL | **PASS** | 11 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-012 | AUTH | P0 | CRITICAL | **PASS** | 143 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-013 | AUTH | P0 | CRITICAL | **PASS** | 275 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-014 | AUTH | P0 | CRITICAL | **PASS** | 187 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-015 | AUTH | P0 | HIGH | **PASS** | 460 | All assertions passed against isolated pugazhtex_test DB. |
| AUTH-016 | AUTH | P0 | MEDIUM | **PASS** | 111 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-001 | AUTHZ | P0 | CRITICAL | **PASS** | 12 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-002 | AUTHZ | P0 | CRITICAL | **PASS** | 6 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-003 | AUTHZ | P0 | CRITICAL | **PASS** | 126 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-004 | AUTHZ | P0 | CRITICAL | **PASS** | 137 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-005 | AUTHZ | P0 | CRITICAL | **PASS** | 136 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-006 | AUTHZ | P0 | CRITICAL | **PASS** | 122 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-007 | AUTHZ | P0 | CRITICAL | **PASS** | 141 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-008 | AUTHZ | P0 | CRITICAL | **PASS** | 454 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-009 | AUTHZ | P0 | CRITICAL | **PASS** | 338 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-010 | AUTHZ | P0 | CRITICAL | **PASS** | 307 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-011 | AUTHZ | P0 | CRITICAL | **PASS** | 319 | All assertions passed against isolated pugazhtex_test DB. |
| AUTHZ-012 | AUTHZ | P0 | HIGH | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| AUTHZ-013 | AUTHZ | P0 | HIGH | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| AUTHZ-014 | AUTHZ | P0 | CRITICAL | **PASS** | 305 | All assertions passed against isolated pugazhtex_test DB. |
| SEC-001 | SEC | P0 | CRITICAL | **PASS** | 14 | All assertions passed against isolated pugazhtex_test DB. |
| SEC-002 | SEC | P0 | CRITICAL | **PASS** | 153 | All assertions passed against isolated pugazhtex_test DB. |
| SEC-003 | SEC | P0 | HIGH | **PASS** | 3 | All assertions passed against isolated pugazhtex_test DB. |
| SEC-004 | SEC | P0 | HIGH | **PASS** | 8 | All assertions passed against isolated pugazhtex_test DB. |
| SEC-005 | SEC | P0 | MEDIUM | **PASS** | 38 | All assertions passed against isolated pugazhtex_test DB. |
| SEC-006 | SEC | P0 | HIGH | **PASS** | 84 | All assertions passed against isolated pugazhtex_test DB. |
| SEC-007 | SEC | P0 | CRITICAL | **PASS** | 32 | Scanned Vite production bundle in dist/assets; 0 leaked secrets or admin credentials detected. |
| SEC-008 | SEC | P0 | CRITICAL | **BLOCKED** | 0 | External security scanner CLI (gitleaks / OWASP dependency-check / OWASP ZAP) not installed in local host PATH. |
| SEC-009 | SEC | P0 | HIGH | **BLOCKED** | 0 | External security scanner CLI (gitleaks / OWASP dependency-check / OWASP ZAP) not installed in local host PATH. |
| SEC-010 | SEC | P0 | HIGH | **BLOCKED** | 0 | External security scanner CLI (gitleaks / OWASP dependency-check / OWASP ZAP) not installed in local host PATH. |
| ORD-001 | ORD | P0 | CRITICAL | **PASS** | 172 | All assertions passed against isolated pugazhtex_test DB. |
| ORD-002 | ORD | P0 | CRITICAL | **PASS** | 180 | All assertions passed against isolated pugazhtex_test DB. |
| ORD-003 | ORD | P0 | HIGH | **PASS** | 306 | All assertions passed against isolated pugazhtex_test DB. |
| ORD-004 | ORD | P0 | HIGH | **PASS** | 129 | All assertions passed against isolated pugazhtex_test DB. |
| ORD-005 | ORD | P0 | CRITICAL | **PASS** | 380 | All assertions passed against isolated pugazhtex_test DB. |
| ORD-006 | ORD | P0 | CRITICAL | **PASS** | 385 | All assertions passed against isolated pugazhtex_test DB. |
| ORD-007 | ORD | P0 | CRITICAL | **PASS** | 468 | All assertions passed against isolated pugazhtex_test DB. |
| ORD-008 | ORD | P0 | HIGH | **PASS** | 319 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-001 | PROD | P1 | HIGH | **PASS** | 32 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-002 | PROD | P1 | MEDIUM | **PASS** | 21 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-003 | PROD | P1 | HIGH | **PASS** | 8 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-004 | PROD | P1 | MEDIUM | **PASS** | 8 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-005 | PROD | P1 | HIGH | **PASS** | 119 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-006 | PROD | P1 | MEDIUM | **PASS** | 112 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-007 | PROD | P1 | MEDIUM | **PASS** | 147 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-008 | PROD | P1 | MEDIUM | **PASS** | 141 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-009 | PROD | P1 | MEDIUM | **PASS** | 176 | All assertions passed against isolated pugazhtex_test DB. |
| PROD-010 | PROD | P1 | HIGH | **PASS** | 143 | All assertions passed against isolated pugazhtex_test DB. |
| FILE-001 | FILE | P1 | HIGH | **PASS** | 127 | All assertions passed against isolated pugazhtex_test DB. |
| FILE-002 | FILE | P1 | HIGH | **PASS** | 111 | All assertions passed against isolated pugazhtex_test DB. |
| FILE-003 | FILE | P1 | MEDIUM | **PASS** | 119 | All assertions passed against isolated pugazhtex_test DB. |
| FILE-004 | FILE | P1 | HIGH | **PASS** | 124 | All assertions passed against isolated pugazhtex_test DB. |
| FILE-005 | FILE | P1 | HIGH | **PASS** | 142 | All assertions passed against isolated pugazhtex_test DB. |
| FILE-006 | FILE | P1 | MEDIUM | **PASS** | 136 | All assertions passed against isolated pugazhtex_test DB. |
| CART-001 | CART | P1 | HIGH | **PASS** | 169 | All assertions passed against isolated pugazhtex_test DB. |
| CART-002 | CART | P1 | HIGH | **PASS** | 140 | All assertions passed against isolated pugazhtex_test DB. |
| CART-003 | CART | P1 | HIGH | **PASS** | 171 | All assertions passed against isolated pugazhtex_test DB. |
| CART-004 | CART | P1 | MEDIUM | **PASS** | 174 | All assertions passed against isolated pugazhtex_test DB. |
| CART-005 | CART | P1 | MEDIUM | **PASS** | 183 | All assertions passed against isolated pugazhtex_test DB. |
| CART-006 | CART | P1 | HIGH | **PASS** | 279 | All assertions passed against isolated pugazhtex_test DB. |
| WISH-001 | WISH | P1 | MEDIUM | **PASS** | 137 | All assertions passed against isolated pugazhtex_test DB. |
| WISH-002 | WISH | P1 | MEDIUM | **PASS** | 156 | All assertions passed against isolated pugazhtex_test DB. |
| WISH-003 | WISH | P1 | LOW | **PASS** | 142 | All assertions passed against isolated pugazhtex_test DB. |
| WISH-004 | WISH | P1 | MEDIUM | **PASS** | 142 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-001 | ENQ | P1 | HIGH | **PASS** | 141 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-002 | ENQ | P1 | MEDIUM | **PASS** | 122 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-003 | ENQ | P1 | HIGH | **PASS** | 152 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-004 | ENQ | P1 | HIGH | **PASS** | 290 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-005 | ENQ | P1 | MEDIUM | **PASS** | 270 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-006 | ENQ | P1 | HIGH | **PASS** | 281 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-007 | ENQ | P1 | HIGH | **PASS** | 313 | All assertions passed against isolated pugazhtex_test DB. |
| ENQ-008 | ENQ | P1 | MEDIUM | **PASS** | 280 | All assertions passed against isolated pugazhtex_test DB. |
| DASH-001 | DASH | P1 | HIGH | **PASS** | 248 | All assertions passed against isolated pugazhtex_test DB. |
| DASH-002 | DASH | P1 | MEDIUM | **PASS** | 198 | All assertions passed against isolated pugazhtex_test DB. |
| DASH-003 | DASH | P1 | MEDIUM | **PASS** | 172 | All assertions passed against isolated pugazhtex_test DB. |
| DASH-004 | DASH | P1 | HIGH | **PASS** | 421 | All assertions passed against isolated pugazhtex_test DB. |
| DB-001 | DB | P1 | CRITICAL | **PASS** | 21 | All assertions passed against isolated pugazhtex_test DB. |
| DB-002 | DB | P1 | CRITICAL | **PASS** | 10 | All assertions passed against isolated pugazhtex_test DB. |
| DB-003 | DB | P1 | HIGH | **PASS** | 11 | All assertions passed against isolated pugazhtex_test DB. |
| DB-004 | DB | P1 | HIGH | **PASS** | 128 | All assertions passed against isolated pugazhtex_test DB. |
| NOTIF-001 | NOTIF | P1 | MEDIUM | **PASS** | 197 | All assertions passed against isolated pugazhtex_test DB. |
| NOTIF-002 | NOTIF | P1 | MEDIUM | **BLOCKED** | 0 | Skipped / Blocked dependency |
| UI-001 | UI | P2 | HIGH | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| UI-002 | UI | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| UI-003 | UI | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| UI-004 | UI | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| UI-005 | UI | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| UI-006 | UI | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| UI-007 | UI | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| UI-008 | UI | P2 | LOW | **NOT_TESTED** | 0 | Manual verification required via Admin QA Dashboard. |
| A11Y-001 | A11Y | P2 | HIGH | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| A11Y-002 | A11Y | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| A11Y-003 | A11Y | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| A11Y-004 | A11Y | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| A11Y-005 | A11Y | P2 | HIGH | **NOT_TESTED** | 0 | Manual verification required via Admin QA Dashboard. |
| A11Y-006 | A11Y | P2 | LOW | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| PERF-001 | PERF | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| PERF-002 | PERF | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| PERF-003 | PERF | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| PERF-004 | PERF | P2 | HIGH | **PASS** | 41 | All assertions passed against isolated pugazhtex_test DB. |
| PERF-005 | PERF | P2 | MEDIUM | **PASS** | 156 | All assertions passed against isolated pugazhtex_test DB. |
| PERF-006 | PERF | P2 | LOW | **PASS** | 35 | Production dist/assets total size is 308.62 KB (under 500 KB budget). |
| ERR-001 | ERR | P2 | HIGH | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| ERR-002 | ERR | P2 | HIGH | **PASS** | 5 | All assertions passed against isolated pugazhtex_test DB. |
| ERR-003 | ERR | P2 | MEDIUM | **PASS** | 9 | All assertions passed against isolated pugazhtex_test DB. |
| ERR-004 | ERR | P2 | MEDIUM | **NOT_TESTED** | 0 | Playwright browser E2E suite pending installation/execution. |
| ERR-005 | ERR | P2 | HIGH | **PASS** | 316 | All assertions passed against isolated pugazhtex_test DB. |
| API-001 | API | P2 | MEDIUM | **PASS** | 26 | All assertions passed against isolated pugazhtex_test DB. |
| API-002 | API | P2 | MEDIUM | **PASS** | 696 | All assertions passed against isolated pugazhtex_test DB. |
| API-003 | API | P2 | MEDIUM | **PASS** | 114 | All assertions passed against isolated pugazhtex_test DB. |
| API-004 | API | P2 | MEDIUM | **PASS** | 128 | All assertions passed against isolated pugazhtex_test DB. |
| API-005 | API | P2 | LOW | **PASS** | 154 | All assertions passed against isolated pugazhtex_test DB. |
