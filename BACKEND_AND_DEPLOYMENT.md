# LOOP INDIA — Backend, External Integrations & Production Release Guide

## 1. Provisioned Firebase Resources (Already Configured)
- **Firebase Project ID**: `gen-lang-client-0866749768`
- **Firestore Database ID**: `ai-studio-android-loopindi-be618389-9ea4-4a6f-a7e0-159ce5aad30f`
- **Android Application ID**: `com.aistudio.loopindia.vrlqzn`
- **Security Rules & Blueprint**: `/firestore.rules` and `/firebase-blueprint.json`

## 2. Cloud Functions Backend (`/backend/functions`)
Deploy the TypeScript Cloud Functions bundle to enable server-side webhooks, recharge fulfillment/refunds, admin monetization reviews, and push notifications:
1. Configure Firebase Function secrets/environment variables:
   - `LOOP_FIRESTORE_DB_ID=ai-studio-android-loopindi-be618389-9ea4-4a6f-a7e0-159ce5aad30f`
   - `RECHARGE_PROVIDER_API_URL` & `RECHARGE_PROVIDER_API_KEY` (licensed BharatBillPay / Recharge API aggregator)
   - `RECHARGE_WEBHOOK_SECRET` (HMAC-SHA256 verification key for recharge provider callbacks)
   - `RAZORPAY_WEBHOOK_SECRET` (or Google Play Real-Time Developer Notification verification secret)
2. Deploy functions:
   ```bash
   cd backend/functions && npm install && npm run deploy
   ```
3. Grant the `admin: true` custom claim to authorized moderation/finance accounts via Firebase Admin SDK before calling `adminReviewMonetization` or `adminPlatformRevenueReport`.

## 3. External Console & SDK Keys Needed Before Play Store Release
- **Firebase Storage & Rules**: Enable Cloud Storage in Firebase Console (`gs://gen-lang-client-0866749768.firebasestorage.app`) to store compressed uploaded reels & thumbnails globally across devices.
- **Firebase Cloud Messaging (FCM)**: Add `firebase-messaging` and upload APNs/Server keys in Firebase Console for push alerts.
- **Google AdMob**: Register the app in AdMob Console, add your `com.google.android.gms.ads.APPLICATION_ID` meta-data tag in `AndroidManifest.xml`, and bind production Native & Rewarded Ad Unit IDs inside `AdMobPolicyController`.
- **Google Play Billing / Razorpay**: Connect your Play Console merchant account and product IDs (`monthly_49`, `quarterly_129`, `yearly_399`) for live INR subscription verification.
- **Release Signing Keystore**: Supply `KEYSTORE_PATH` (`my-upload-key.jks`), `STORE_PASSWORD`, and `KEY_PASSWORD` in CI secrets (`.github/workflows/android-release.yml`) to generate signed Release APKs and `.aab` bundles.
