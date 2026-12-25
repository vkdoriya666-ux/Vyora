# VYORA Production Launch Guide

All application code, security rules, FCM client & backend functions, R8/ProGuard shrinking rules, backup exclusions, legal dialogs, and the GitHub Actions APK workflow are ready inside this repository.

Complete these external console-only steps to go live on Google Play Store:

## 1. Deploy Cloud Functions (Background Push & Play Receipt Verifier)
```bash
cd functions
npm install
npm run check
cd ..
firebase deploy --only functions
```
Functions deployed from `functions/index.js`:
- `sendPushOnNotification` — watches `notifications/{notificationId}` on database `ai-studio-android-vyora-7f9f7978-45a8-43b3-b7cc-7b3b7ff862f1`, sends multicast FCM alerts to opted-in `user_devices.fcmToken` devices, and prunes stale tokens.
- `verifyPlayPurchase` — zero-trust HTTPS callable that verifies receipts via the Google Play Developer API before atomically fulfilling credits/memberships and writing immutable `transactions`.

## 2. Create Google Play Console Products (Matching `VyoraCatalog`)
- **Subscriptions:** `tier_nova` ($4.99/mo), `tier_cosmic` ($11.99/mo), `tier_founder` ($24.99/mo)
- **In-app Consumables (Credit Packs):** `pack_500` ($2.99), `pack_1200` ($5.99), `pack_3000` ($12.99)
- Grant the Cloud Functions service account **View financial data, orders, and cancellation survey responses** inside **Play Console → API access**.

## 3. Generate Release Upload Keystore (Keep Secret — Never Commit!)
```bash
keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```
Set these environment variables / secrets in your CI or release build environment:
- `KEYSTORE_PATH`
- `STORE_PASSWORD`
- `KEY_PASSWORD`

Then build the signed Play Store bundle:
```bash
./gradlew :app:bundleRelease
```

## 4. Enable Phone OTP & Release SHA Fingerprints
1. Extract release SHA-1 and SHA-256 from your upload keystore (`keytool -list -v -keystore my-upload-key.jks`).
2. Add both fingerprints to **Firebase Console → Project Settings → Android App (`com.aistudio.vyora.kxpzqm`)**.
3. Enable **Phone** under **Firebase Console → Authentication → Sign-in method**.

## 5. Play Store Listing & Privacy Policy URL
1. Host `privacy-policy.html` on GitHub Pages or Firebase Hosting and paste the HTTPS URL into **Play Console → App content → Privacy policy**.
2. Complete the **Data safety** form (account info, user-generated content, optional audio/photos via Photo Picker, in-app account deletion enabled).
3. Upload `app/build/outputs/bundle/release/app-release.aab` to Internal Testing first, then Production.
