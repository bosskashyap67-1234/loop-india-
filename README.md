# LOOP INDIA Admin Panel

Separate web operations console for LOOP INDIA administrators (`admin === true` Firebase Auth custom claim required).

## Setup & Deployment

1. Add a Web App to Firebase project `gen-lang-client-0866749768` in Firebase Console to obtain your Web API key (`apiKey` / `appId`).
2. Provide `window.LOOP_FIREBASE_CONFIG` or update `firebaseConfig` in `app.js` with the Web App config.
3. Grant the `admin: true` custom claim to authorized admin accounts using Firebase Admin SDK (server-side only):
   ```js
   await getAuth().setCustomUserClaims(uid, { admin: true });
   ```
4. Serve `/admin-panel/` over HTTPS (e.g., Firebase Hosting) or locally for testing:
   ```bash
   npx serve admin-panel
   ```

## Security Notes
- Normal Android app accounts do **not** have `admin: true` claims and are rejected at login and by Firestore Security Rules.
- Private 1-to-1 DMs (`conversations` and `messages`) remain strictly participant-only and cannot be queried even by admins.
