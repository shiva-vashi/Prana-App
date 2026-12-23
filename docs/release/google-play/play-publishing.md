# Play Publishing

> **First time?** Follow [publish-to-google-play.md](publish-to-google-play.md), a step-by-step walkthrough. This page is the technical reference.

How Prana reaches the Play Store. The App Release workflow produces a signed `.aab`
and a GitHub Release; this doc covers the one-time Play setup and the per-release
upload.

## One-time: upload key + Play App Signing

1. Generate an **upload key** (kept offline, never committed):

   ```bash
   keytool -genkeypair -v -keystore upload.jks -alias prana-upload \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Enroll in **Play App Signing** when creating the app in the Play Console.
   Google holds the real app-signing key; you sign uploads with the upload key.

3. Add the keystore to CI as secrets (see the release checklist). Locally, create
   a gitignored `keystore.properties` at the repo root:

   ```properties
   storeFile=/absolute/path/to/upload.jks
   storePassword=…
   keyAlias=prana-upload
   keyPassword=…
   ```

   Without it, `assembleRelease` falls back to the debug key (fine for local smoke
   tests) and `bundleRelease` stops with an error, because Play refuses that key.

## Per-release upload (internal track first)

**Manual (start here):** run App Release as a **draft**, download the `.aab` from the draft release and upload
it to the Play Console **Internal testing** track. Promote to Closed → Production
with a staged rollout.

**Automated (later):** add a `PLAY_SERVICE_ACCOUNT_JSON` secret and a publish
step (e.g. `r0adkll/upload-google-play`) to the App Release workflow targeting the
`internal` track. Gate production promotion on a manual approval.

## Data Safety form

Complete truthfully. Prana is **local-first**, which is its biggest privacy
asset:

- **Data collected:** none, by default. The japa count and history stay **on the
  device** (SQLDelight) and are never transmitted.
- **Crash reports:** kept on the phone. The user may email one; the app itself sends nothing.
- **Analytics:** the app has none, and no crash reporting vendor. If a real analytics/crash vendor is wired later, it must be **opt-in
  or anonymous**, declared here, and gated behind consent. Treat devotional
  usage data as sensitive-by-association.
- **Permissions:** `VIBRATE` (haptics for taps, counting and breathing, and the bell of a silence), `POST_NOTIFICATIONS` (the optional
  reminders and the bell of a silence; asked for only when one is turned on or started),
  `RECEIVE_BOOT_COMPLETED` (sets the reminders and the bell of a silence again after a restart) and `SCHEDULE_EXACT_ALARM`
  (the bell of a timed silence and the reminders on time; off until the user allows it; the restricted one is `USE_EXACT_ALARM`, which Prana doesn't use). No internet. Each new permission is
  justified in code review and reflected here.
- **Account / sync:** none. If sync is added, update this form before shipping it.

## Health apps declaration

Every app must fill in this form. Prana has guided breathing and timed silent sitting, so choose
**Stress Management, Relaxation, Mental Acuity**. It gives no medical advice and uses no Health Connect data.
See [Google's help page](https://support.google.com/googleplay/android-developer/answer/14738291).

The [health policy](https://support.google.com/googleplay/android-developer/answer/16679511) also asks for a
"not a medical device" disclaimer in the store description and a reminder to consult a healthcare professional.
Both are in [store-listing.md](store-listing.md) and on the app's About page (`about_health`). Keep the two the same.

## Crash symbols

Nothing to upload: the App Bundle holds the R8 mapping, so Play de-obfuscates crash reports by itself.
For an APK's crash, the file is `androidApp/build/outputs/mapping/release/mapping.txt` of that same build.
