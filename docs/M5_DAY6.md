# M5 Day 6 — Reports and reviewer workspace

GET `/api/reports/{applicationId}` returns a PDF attachment for active ADMIN/OFFICER accounts only. The server resolves the actor from authentication; institution users cannot export reviewer-only findings. Each request creates a new immutable PDF snapshot, export metadata, and REPORT_EXPORTED audit event in one transaction. The event means prepared for export, not confirmed delivery. No historical snapshot retrieval API is exposed.

The report includes saved compliance evaluations, all finding severities and review statuses, advisory labels, evidence version references, and recorded application decision. It does not run checks or infer approval from missing results. Standard PDF Helvetica replaces unsupported characters with `?`, disclosed in the report. No OCR files or external resources are embedded.

The existing JPA schema-update configuration creates validation_reports and report_exports. Production deployments using migrations should create equivalent tables including LONGBLOB pdf storage and a report_exports.report_id foreign key. Every export retains the exact PDF; configure retention/storage monitoring before large-scale usage.

Reviewer decision controls are deliberately disabled pending M1's state transition/decision API. No undocumented endpoint or local-only status update is used. Wire submission and refresh after M1 publishes the contract, then verify role and state checks server-side.

Audit timestamps use local display time with an explicit UTC tooltip and machine-readable time. Export uses authenticated Axios binary requests with loading/error handling and an object URL released after download initiation.

Validation: backend 222 tests passed; frontend 47 tests passed; production build and lint on Day 6 changed files passed. Edge smoke checks with fixture APIs passed for reviewer export failure/retry/download and institution visibility. An eight-page PDF fixture was rendered and visually inspected. Live MySQL/end-to-end persistence was not exercised. Full-project lint still reports four pre-existing set-state-in-effect errors in ExtractedFieldEditForm, FilePreviewModal, ComplianceChecklist and VerificationHistory; those team files are unchanged.
