# Firebase Service Management Setup (Prompt 09)

This document details the Firestore schema, security rules, and manual setup steps for the GarageFlow Service Management Module (native Android / Kotlin / Jetpack Compose).

## 1. Provisioned Collections (under `garages/{garageId}`)

- `serviceCategories/{categoryId}` — Customizable garage categories (16 standard templates can be seeded idempotently by the Owner). Referenced categories cannot be deleted; archive safely instead.
- `serviceCodeIndex/{normalizedCodeKey}` — Atomic unique-code reservation docs written inside a Firestore transaction to prevent duplicate service codes within the same garage under concurrent creation.
- `services/{serviceId}` — Service catalog items (`labourCharge`, `estimatedDurationMinutes`, garage-driven tax settings, optional `checklist`, optional `requiredParts`, `active`, `archived`, `draft`, `usageCount`, `lastPriceUpdatedAtMs`). Hard delete is blocked by rules (`allow delete: if false`).
- `servicePackages/{packageId}` — Service bundles with server-rule validation (`packagePrice >= 0`, `discountAmount >= 0`, `packagePrice <= individualServicesTotal + 0.01`). Hard delete is blocked (`allow delete: if false`).
- `servicePriceHistory/{historyId}` — Append-only immutable audit log of initial, single, and bulk price changes (`allow update, delete: if false`).
- `jobCards/{jobId}.selectedServices` — Immutable value snapshots copied onto Job Cards when services/packages are selected so future catalog price updates or archival never alter historical job cards or invoices.

## 2. RBAC Permissions Added (48 total)

- `service.view` — Read service catalog, categories, checklists, and packages (default for Owner, Staff, Mechanic, Helper).
- `service.create` — Create categories, services, and packages (Owner default; assignable to Staff).
- `service.edit` — Edit non-price service/package details (Owner default; assignable to Staff).
- `service.price.manage` *(sensitive)* — Update labour charges, bulk prices, package discounts, and manual job card price overrides (Owner default; explicitly assignable to Staff).
- `service.archive` *(sensitive)* — Archive/restore categories, services, and packages (Owner default; explicitly assignable to Staff).

`preferences/ownerDashboard` is readable (`get`) by active garage members with `service.view`, `jobcard.view`, or `jobcard.estimate.create` so GST rates always follow the garage's real configured tax settings (write access remains Owner-only).

## 3. Manual Setup Still Required for Optional Cloud Features

- **Firebase Storage** (not provisioned): Optional service thumbnail photos are compressed and saved locally on-device with `storageStatus = "LOCAL_ONLY"`. Provision Firebase Storage in Firebase Console to sync photos across devices.
- **Firebase AI Logic + App Check** (not provisioned): The **Assistant** tab intentionally shows an unavailable state rather than generating fake diagnoses or simulated AI suggestions. Provision `ai_logic` and configure App Check in `MainActivity.kt` to enable real AI-assisted service recommendations.
- **Composite Indexes**: Currently filtering/sorting runs client-side on the garage's real-time snapshot streams, so no extra composite indexes are required. If a single garage exceeds several thousand services, add Firestore composite indexes on `(archived, active, categoryId, name)`.
- **Rules Testing & Deployment**:
  - Test: `firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"`
  - Deploy: `rpc_action(service_name="fax", method_name="DeployRules", arguments={})`
