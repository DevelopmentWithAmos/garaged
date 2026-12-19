# GarageFlow Admin Panel — Firebase & Backend Setup Guide

This document describes the Firestore collections, security boundaries, composite indexes, and external backend services required for the GarageFlow Admin Panel.

> **Platform note:** This workspace runs **Android (Kotlin / Jetpack Compose)**. Flutter/Dart SDKs are not installed in this environment. All Firestore collections, models, security rules, and Admin UI screens are implemented natively with live Cloud Firestore data (no fake stats or dummy records).

## 1. Firestore Collections

| Collection | Responsibility | Read Access | Write Access |
| --- | --- | --- | --- |
| `users/{uid}` | User profiles, role, garage link, active flag, optional `adminNotes` | Self or Admin | Owner self-profile fields; Admin `active`/`adminNotes` only (no delete) |
| `garages/{garageId}` | Registered garage tenants (`PENDING`, `ACTIVE`, `REJECTED`, `SUSPENDED`) | `ownerId` or Admin | Owner edits details while active/pending; Admin status/reason/notes only (no delete) |
| `garages/{garageId}/members/{memberUid}` | Team membership & bounded RBAC permissions | Member, Garage Owner, or Admin (`collectionGroup('members')`) | Owner edits Staff/Mechanic/Helper; Admin may suspend `active` only (no RBAC tampering) |
| `garages/{garageId}/permissionLogs/{logId}` | Append-only permission change history | Garage Owner or Admin | Active Garage Owner create only (immutable) |
| `auditLogs/{logId}` | Append-only platform & garage audit trail | Actor or Admin | Authenticated create with `actorUid == auth.uid` (immutable) |
| `garageInvitations/{invitationId}` | Role invitations with 7-day expiry | Inviter or Admin | Active Owner/Admin create; inviter revoke |
| `platformSettings/global` | Branding, support contacts, trial defaults, maintenance mode, policies | Signed-in users | Admin only |
| `subscriptionPlans/{planId}` | Configurable SaaS pricing plans & limits | Signed-in users | Admin create/update (no delete — deactivate instead) |
| `subscriptions/{subscriptionId}` | Per-garage subscription state (`ACTIVE`, `TRIAL`, `EXPIRED`, `CANCELLED`, `PAYMENT_PENDING`, `SUSPENDED`) | Owner or Admin | Admin create/update (no auto-charging) |
| `platformPayments/{paymentId}` | Gateway-verified payment ledger | Owner or Admin | **Backend webhook / Admin SDK only** (`allow write: if false`) |
| `supportTickets/{ticketId}` | Support requests / complaints + `replies/{replyId}` subcollection | Submitter or Admin | User creates `OPEN`; Admin triages; replies append-only |
| `platformAnnouncements/{announcementId}` | Announcements queued for backend FCM dispatch (`QUEUED_FOR_BACKEND`) | Signed-in users | Admin create only |
| `platformAnalytics/{docId}` | Backend-aggregated platform statistics | Admin only | **Cloud Functions / Admin SDK only** |
| `admins/{adminUid}` | Server-managed Admin allowlist | Own UID | Console / Admin SDK only |

## 2. Recommended Firestore Composite Indexes

Create these if your dataset grows and you add server-side sorting/filtering queries:

1. `garages`: `(registrationStatus ASC, createdAt DESC)`
2. `users`: `(role ASC, active ASC, createdAt DESC)`
3. `subscriptions`: `(status ASC, expiryDate ASC)`
4. `platformPayments`: `(paymentStatus ASC, createdAt DESC)`
5. `supportTickets`: `(status ASC, priority DESC, updatedAt DESC)`
6. `auditLogs`: `(action ASC, createdAt DESC)` and `(garageId ASC, createdAt DESC)`

## 3. Required External Backend Services (Not Provisioned Here)

The following require manual setup in your Firebase / Cloud project because this environment only provisions **Cloud Firestore + Google Sign-In**:

1. **Firebase Cloud Functions & Custom Claims**:
   - Mint `admin: true` custom claims securely via Admin SDK.
   - Maintain aggregated `platformAnalytics/current` counters on Firestore triggers to minimize read costs at scale.
2. **Firebase Cloud Messaging (FCM)**:
   - Deploy a Firestore `onCreate` trigger on `platformAnnouncements/{announcementId}` to resolve target audiences (`ALL_GARAGES`, `ACTIVE_GARAGES`, `TRIAL_USERS`, `EXPIRING_SUBSCRIPTIONS`, `SELECTED_PLAN`), respect user notification preferences, send push notifications, and update `deliveryStatus`.
3. **Payment Gateway Backend (Stripe / Razorpay)**:
   - Never process cards or mark `platformPayments` as `SUCCEEDED` from the mobile client.
   - Implement a signed webhook endpoint in Cloud Functions that verifies the gateway signature, writes `platformPayments/{paymentId}`, and updates `subscriptions/{garageId}`.
   - Never store card numbers or CVV values in Firestore.
4. **Firebase Storage** (optional):
   - Required if collecting uploaded garage registration documents or logo images.
5. **Email/Password Authentication**:
   - Enable in Firebase Console if desired alongside the provisioned Google Sign-In flow.
