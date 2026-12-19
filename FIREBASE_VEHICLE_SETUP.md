# GarageFlow — Smart Vehicle Management & OCR Setup (Prompt 07)

## Platform Scope
This workspace runs **Android (Kotlin / Jetpack Compose / Gradle)**. No Flutter/Dart SDK is installed in this environment. Prompt 07 has been implemented inside the existing Android project reusing `OwnerFirebaseRepository`, `OwnerViewModel`, `RbacSystem`, and the centralized `garages/{garageId}/vehicles` collection (no duplicate repositories or collections).

## On-Device Number Plate OCR & Camera Setup
- **Libraries added**:
  - `androidx.camera:camera-core / camera2 / lifecycle / view` (`1.5.0` from `gradle/libs.versions.toml`)
  - `com.google.mlkit:text-recognition:16.0.1` (bundled/on-device Latin OCR — no API key required)
- **Permissions**:
  - `android.permission.CAMERA` (runtime requested via Compose `ActivityResultContracts.RequestPermission()`)
  - `<uses-feature android.hardware.camera android:required="false" />`
  - **Zero** broad storage permissions (`READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`). Photo selection uses the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
- **OCR Behavior & Guardrails**:
  - Crops the center horizontal plate band first, with a full-frame fallback.
  - Repairs common positional Indian OCR confusions (`O/0`, `I/1`, `S/5`, `B/8`, etc.) as **suggestions only**.
  - Never auto-saves uncertain OCR output or assumes vehicle ownership/mobile number from a plate.

## Firestore Collections & Recommended Indexes
- `garages/{garageId}/vehicles/{vehicleId}` (extended backward-compatibly with `normalizedRegistrationNumber`, `vehicleCode`, `manufacturer`, `model`, `variant`, `transmission`, `colour`, `engineNumber`, `chassisNumber`, `vehicleStatus`, `photoReferences`, expiry fields)
  - Subcollections:
    - `vehicleInspections/{inspectionId}` (**append-only** — never overwrite/delete prior inspections)
    - `vehicleOdometerHistory/{entryId}` (**append-only** — tracks previous reading, delta, and correction warnings)
    - `vehicleReminders/{reminderId}` (no client hard deletes)
- `garages/{garageId}/vehicleCheckIns/{checkInId}` (unique `CHK-XXXXXX` ref, 9 consistent statuses, linked `jobCardId`)

Recommended composite indexes (if dataset grows large):
1. `vehicles`: `(vehicleStatus ASC, branchId ASC, createdAt DESC)`
2. `vehicles`: `(normalizedRegistrationNumber ASC, vehicleStatus ASC)`
3. `vehicleCheckIns`: `(status ASC, branchId ASC, arrivalAtMs DESC)`

## Photo Storage & Firebase Storage Rules Template
Firebase Storage is **not provisioned** in this AI Studio environment. Vehicle and inspection photos are compressed on-device (max `1280px` JPEG, `<= 5 MB`), stored in app-private storage (`filesDir/vehicle_photos/{garageId}/{vehicleId}/`), and recorded in Firestore with `storageStatus: "LOCAL_ONLY"`.

When enabling Firebase Storage manually in the Firebase Console, apply strict tenant isolation rules:

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /garages/{garageId}/vehicles/{vehicleId}/{fileName} {
      allow read: if request.auth != null &&
        firestore.exists(/databases/(default)/documents/garages/$(garageId)/members/$(request.auth.uid));
      allow write: if request.auth != null &&
        request.resource.size <= 5 * 1024 * 1024 &&
        request.resource.contentType.matches('image/.*') &&
        (
          firestore.get(/databases/(default)/documents/garages/$(garageId)).data.ownerId == request.auth.uid ||
          'vehicle.photos.upload' in firestore.get(/databases/(default)/documents/garages/$(garageId)/members/$(request.auth.uid)).data.permissions
        );
    }
  }
}
```

## External Setup Still Required for Full Production SaaS
- **Firebase Storage**: Enable in Firebase Console and upload compressed local files using the rules template above.
- **Automated Reminders & WhatsApp/SMS**: Scheduled reminder delivery requires Cloud Functions + FCM / WhatsApp Business API credentials (implemented in the dedicated Automation module).
- **Physical Camera / OCR Verification**: Test live CameraX + ML Kit scanning on a real Android device with varied Indian number plates and lighting conditions.
