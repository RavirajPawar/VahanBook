# VahanBook — Firestore Security Rules

VahanBook shares the **`smaran`** Firebase project and uses a **Shared Partner Workspace** model with invite-only Firebase Email/Password authentication. Both partners share full CRUD access to `vehicles/{vehicleId}`, `pool_transactions/{txId}`, `partner_profiles/{uid}`, and `vahanbook_config/{docId}`, while Smaran's `users/{userId}/tasks/{taskId}` remains strictly isolated per user and all other paths are denied by default.

## Production Rules (`firestore.rules`)

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // 1. Smaran (Personal Todo App — strictly isolated per user)
    match /users/{userId}/tasks/{taskId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }

    // 2. VahanBook (Shared Partner Workspace)
    // Optional hardening later: replace `request.auth != null` with
    // `request.auth != null && request.auth.uid in ['YOUR_UID', 'FRIEND_UID']`
    function isVahanBookPartner() {
      return request.auth != null;
    }

    match /vehicles/{vehicleId} {
      allow read, write: if isVahanBookPartner();
    }

    match /pool_transactions/{txId} {
      allow read, write: if isVahanBookPartner();
    }

    match /partner_profiles/{uid} {
      allow read, write: if isVahanBookPartner();
    }

    match /vahanbook_config/{docId} {
      allow read, write: if isVahanBookPartner();
    }

    // Default deny on all other paths
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

## Firebase Console Setup (4 Steps)
1. **Register Android App:** In the shared `smaran` Firebase project, add an Android app with package name `com.vahanbook.app`, download `google-services.json`, and place it at `app/google-services.json` (ensure `google-services.json` is in your root `.gitignore`).
2. **Enable Invite-Only Auth:** Go to **Build → Authentication → Sign-in method**, enable **Email/Password** (keep Anonymous disabled), then manually add your and your partner's accounts under **Authentication → Users → Add user**.
3. **Firestore Database:** Uses the existing `asia-south1` (Mumbai) Firestore database in production mode.
4. **Publish Rules:** Open the **Rules** tab, paste the `firestore.rules` block above, and click **Publish**. *(Once both partner accounts are created, optionally copy both UIDs into the `isVahanBookPartner()` allow-list for maximum lockdown.)*