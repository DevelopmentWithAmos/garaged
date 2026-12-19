# GarageFlow Prompt 08 — Job Card Management System Setup

## Platform Note
This workspace builds **Android (Kotlin / Jetpack Compose / Gradle)**. It does **not** include Flutter/Dart SDKs or iOS toolchains.

## Firestore Data Structure (Centralized — Zero Duplicate Collections)
- `garages/{garageId}/counters/jobCards_{year}` — atomic integer sequence counter (`GF-2026-000001`). Increments strictly by `+1` inside `db.runTransaction`.
- `garages/{garageId}/jobCards/{jobCardId}` — main job card document (uses caller-supplied `idempotencyKey` as doc ID to prevent duplicate taps/retries).
  - `inspections/{inspectionId}` — append-only inspection checklist & diagnosis records.
  - `estimates/{estimateId}` — immutable versioned estimate revisions (never overwrites a shared estimate).
  - `approvalRecords/{approvalId}` — append-only customer estimate & additional-work approval records.
  - `repairTasks/{taskId}` — assigned technician tasks and additional work flags.
  - `jobStatusHistory/{entryId}` — append-only lifecycle transition log with pause reasons & active work duration.
  - `partRequests/{reqId}` — spare part requests (`PENDING`, `APPROVED`, `REJECTED`, `ISSUED`, `RETURNED`). Warehouse stock in `garages/{garageId}/parts/{partId}` is **only** updated via `processPartRequestTransaction`.
  - `qualityChecks/{qcId}` — append-only pre-delivery QC sign-offs.
- `garages/{garageId}/preferences/inspectionTemplates` — Owner-configurable inspection categories, QC items, and PDF terms.

## Recommended Firestore Composite Indexes
If you query large job card collections server-side with `where` + `orderBy`:
- `jobCards`: `(branchId ASC, status ASC, updatedAt DESC)`
- `jobCards`: `(assignedMechanicIds CONTAINS, updatedAt DESC)`
- `jobCards`: `(customerId ASC, createdAt DESC)`
- `jobCards`: `(vehicleId ASC, createdAt DESC)`

## Security & RBAC Permissions (43 total)
New Prompt 08 permissions enforced both in `AuthorizationService` and `firestore.rules`:
- `jobcard.inspect`
- `jobcard.estimate.create`
- `jobcard.estimate.approve` (sensitive)
- `jobcard.status.update`
- `jobcard.quality_check` (sensitive)
- `jobcard.cancel` (sensitive)
- `jobcard.documents.export`

Mechanics and Helpers are restricted by Firestore rules to read only job cards where their UID is assigned (`assignedMechanicIds`, `assignedHelperIds`, `leadMechanicId`, or `assignedMechanicId`).

## Printable Job Card PDF
Generated offline via Android's built-in `PdfDocument` (`JobCardPdfGenerator.kt`) and safely shared/previewed through `FileProvider` (`res/xml/file_paths.xml`) and `PrintManager` — no broad storage permissions or fabricated signatures.

## Services Requiring Manual Console Setup / Future Prompts
- **Firebase Storage** (not provisioned in this workspace): Repair/arrival photos are compressed and saved privately on-device (`LOCAL_ONLY`).
- **Cloud Functions / FCM Push / WhatsApp & SMS Automation**: Trigger keys are prepared in `CommunicationTriggerEvent`; actual server-side message dispatch and push delivery require Cloud Functions and provider keys.
- **Firebase AI Logic**: Currently uses deterministic human-reviewed checklist suggestions, missing-info detection, and factual summaries. Cloud Gemini suggestions require provisioning `ai_logic` via Firebase setup.
