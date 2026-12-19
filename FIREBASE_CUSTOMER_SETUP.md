# GarageFlow Customer Management — Firebase & Integration Guide

## 1. Centralized Firestore Collections
No duplicate customer collections were created. Prompt 06 extends the existing centralized garage collections:

- `garages/{garageId}/customers/{customerId}`
  - Fields: `customerCode`, `garageId`, `fullName`, `phone`, `normalizedMobile`, `alternateMobile`, `email`, `address`, `city`, `state`, `pinCode`, `preferredContactMethod`, `whatsappConsent`, `smsConsent`, `marketingConsent`, `notes`, `customerStatus` (`ACTIVE` | `ARCHIVED`), `customLabels`, `createdBy`, `createdByName`, `nextServiceDueMs`, `branchId`, `createdAt`, `updatedAt`.
  - Hard deletion is blocked (`allow delete: if false`); use `customerStatus = "ARCHIVED"` for soft deletion.
- `garages/{garageId}/customers/{customerId}/notes/{noteId}`
  - Fields: `content`, `sensitive`, `createdByUid`, `createdByName`, `createdAt`, `updatedAt`.
- `garages/{garageId}/customers/{customerId}/followUps/{followUpId}`
  - Fields: `title`, `category`, `dueDateMs`, `completed`, `notes`, `createdByUid`, `createdByName`, `createdAt`, `updatedAt`.
- `garages/{garageId}/customers/{customerId}/communicationLogs/{logId}` (append-only)
  - Fields: `channel`, `templateType`, `preview`, `deliveryState` (`OPENED_IN_APP` | `QUEUED_FOR_BACKEND`), `actorUid`, `actorName`, `createdAt`.
- Vehicles, Job Cards, and Invoices remain exclusively in their centralized collections (`garages/{garageId}/vehicles`, `jobCards`, `invoices`) and are linked via `customerId`.

## 2. Recommended Composite Indexes (For Very Large Datasets)
Current real-time listeners query within `garages/{garageId}` without cross-collection indexes. When switching to server-side paged queries (>10k customers), create:
- `customers`: `(customerStatus ASC, createdAt DESC)`
- `customers`: `(normalizedMobile ASC, customerStatus ASC)`
- `customers`: `(branchId ASC, customerStatus ASC, createdAt DESC)`
- `followUps`: `(completed ASC, dueDateMs ASC)`

## 3. Firebase Storage & Permissions
- CSV Import and Export use Android's zero-permission **Storage Access Framework** (`OpenDocument` / `CreateDocument("text/csv")`), so no broad storage permissions or Firebase Storage buckets are required for CSV.
- Voice-Based Customer Entry uses Android's standard `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` (zero `RECORD_AUDIO` permission) and always requires manual confirmation before saving.
- Garage/customer image uploads require enabling **Firebase Storage** in the Firebase Console.

## 4. Cloud Functions & External APIs Required for Full Automation
- **Automated WhatsApp Business API / SMS Delivery**: Opening WhatsApp/SMS in the app launches the device app and logs `OPENED_IN_APP` (never fabricated as sent). Automated templated delivery requires Cloud Functions + an approved provider (Meta WhatsApp Cloud API, Twilio, or MSG91).
- **Scheduled Service Reminders (FCM)**: Daily Cloud Scheduler + Cloud Function querying `nextServiceDueMs` and delivering FCM push / email reminders where consented.
- **Server-Side Duplicate Enforcement**: Optional Firestore trigger or callable Function if strict atomic uniqueness across concurrent reception desks is required.
