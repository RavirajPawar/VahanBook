# VahanBook — Firestore Security Rules

VahanBook uses a **Shared Partner Workspace** model with invite-only Firebase Email/Password authentication. Both partners share full CRUD access to `vehicles/{vehicleId}` and `pool_transactions/{txId}`, while all unauthenticated access and unknown collections are denied by default.

## Production Rules (`firestore.rules`)

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Helper: Authenticated partner check
    // Optional hardening: once both partner accounts are created in Firebase Auth,
    // replace `request.auth != null` with:
    //   request.auth != null && request.auth.uid in ['PARTNER_1_UID', 'PARTNER_2_UID']
    function isPartner() {
      return request.auth != null;
    }

    match /vehicles/{vehicleId} {
      allow read, write: if isPartner();
    }

    match /pool_transactions/{txId} {
      allow read, write: if isPartner();
    }

    // Default deny on all other paths
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

## Firebase Console Setup (4 Steps)
1. **Register Android App:** In the `VahanBook` Firebase project, add an Android app with package name `com.vahanbook.app`, download `google-services.json`, and place it at `app/google-services.json` (ensure `google-services.json` is in your root `.gitignore`).
2. **Enable Invite-Only Auth:** Go to **Build → Authentication → Sign-in method**, enable **Email/Password** (keep Anonymous disabled), then manually add your and your partner's accounts under **Authentication → Users → Add user**.
3. **Create Firestore Database:** Go to **Build → Firestore Database → Create database**, pick region **`asia-south1` (Mumbai)**, and start in **production mode**.
4. **Publish Rules:** Open the **Rules** tab, paste the `firestore.rules` block above, and click **Publish**. *(Once both partner accounts are created, optionally copy both UIDs into the `isPartner()` allow-list for maximum lockdown.)*