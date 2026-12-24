# Publish Prana to Google Play — First-Time Guide

> **Planned.** You need a developer account of the right type (**settle this first, see Step 1**) and, for a personal account, a 14-day closed test with 12+ testers.
>
> **Prana 1.0.0 was given out on GitHub and is on some phones, so decide about the key before Steps 3 and 7:**
> - Don't create a new key in Step 3 if you still have the one that signed 1.0.0. Use that one, and back it up first: GitHub's `KEYSTORE_BASE64` secret can't be read back.
> - In Step 7, **Use Google-generated key** signs the Play app differently from the GitHub app. People who have the GitHub app then can't update to the Play one: they must back up, uninstall and restore. To avoid that, give Play App Signing the existing key instead. This is hard to change after the first release.

Everything from "I have the app on my phone" to "anyone can install it from the Play Store", in order. Plan on **an afternoon of work**, then **about 2–3 weeks of waiting** (Google requires a 14-day test for new personal accounts, see Step 7).

> You'll do the Play Console steps yourself in a browser. Every file and text you need is already in this project.

---

## Before you start: what's ready

| Item | Where | Status |
|---|---|---|
| App version 1.1.0 | `gradle/libs.versions.toml` | ✅ |
| App icon (in-app + 512 px) | `docs/release/google-play/play-icon-512.png` | ✅ |
| Store text | `docs/release/google-play/store-listing.md` | ✅ |
| Store text in Hindi and Telugu | `docs/release/google-play/store-listing-translations.md` | ⚠️ have a native speaker read it and the app |
| Privacy policy text | `docs/privacy-policy.md` | ⚠️ online, but the text of 24 December 2026 only shows once `stage` is merged into `main`. Check it then |
| Feedback / Privacy / About pages | In the app: **≡ More** | ✅ |
| Phone and foldable screenshots | `docs/screenshots/`, listed in [store-listing.md](store-listing.md#alt-text-max-140-each) | ✅ |
| Feature graphic | `docs/release/google-play/feature-graphic.png` | ✅ |
| Upload key | GitHub secrets, used by App Release | ⚠️ find your own copy and back it up (Step 3) |

---

## Step 1 — Create a Google Play developer account (one time)

1. Go to **play.google.com/console** and sign in with the Google account you want to own the app. It can be **shiva.vashi.hari@gmail.com**.
2. Choose the account type, see below. **Ask Google before you pay.**
3. Pay the **one-time US$25** fee.
4. Verify your identity. Google asks for ID and may take a few days.
5. Verify a phone number and the contact email.

### Personal or organization?

Google's rules don't say clearly which one Prana needs:

- "Health apps, such as Medical apps and Human Subjects Research apps" [must use an **organization** account](https://support.google.com/googleplay/android-developer/answer/10788890).
- Prana is not a medical app. But Google's [list of health apps](https://support.google.com/googleplay/android-developer/answer/13996367) also names stress management and meditation, which is what Breathe and Silence are.

So ask [Play Console support](https://support.google.com/googleplay/android-developer/gethelp) (you must be signed in; if it wants a developer account first, ask in the [developer community](https://support.google.com/googleplay/android-developer/community)): *"My app is a mantra counter with a breathing timer and a meditation timer. It is not medical. In the health apps declaration I will choose Stress Management, Relaxation, Mental Acuity. Do I need an organization account?"* Keep the answer.

| | Personal | Organization |
|---|---|---|
| Needs | Your ID | A registered organization and its [D-U-N-S number](https://support.google.com/googleplay/android-developer/answer/13634885) |
| Shown on Google Play | Your **legal name** | The organization's name |
| Closed test with 12 testers (Step 7) | Required | Google asks it only of personal accounts |

Don't choose "no health features" in the declaration to get around this. Breathe and Silence are in the store text, so the answer would be wrong, and Google can remove an app for that.

## Step 2 — Put the privacy policy online (done)

This is already set up. Only check that the page opens and has the date of `docs/privacy-policy.md`; the steps are here in case it ever has to be redone.

Google needs a public web link. This repo is public, so GitHub Pages can serve it straight from the `docs` folder:

1. On github.com, open **shiva-vashi/Prana-App → Settings → Pages**.
2. Under *Build and deployment*, choose **Deploy from a branch**, pick **main** and **/docs**, then **Save**.
3. Wait 1–2 minutes, then open **https://shiva-vashi.github.io/Prana-App/**. You should see the privacy policy (`docs/privacy-policy.md`).

The same site also hosts **`docs/g.html`**, the page group share links open (**https://shiva-vashi.github.io/Prana-App/g.html**). It hands the link to the app, so tapping a shared group offers to add it.

Both links are built into the app: `PRIVACY_URL` in `feature/settings/src/commonMain/kotlin/com/shivavashi/prana/feature/settings/AppInfo.kt` and `WEB_PAGE` in `core/model/src/commonMain/kotlin/com/shivavashi/prana/model/GroupShare.kt`. If you ever rename the repo, change both.

## Step 3 — Create your upload key (only if the 1.0.0 key is lost)

The upload key proves future updates come from you.

1. Open PowerShell and make a safe folder *outside* the project, e.g. `C:\Keys`:
   ```powershell
   New-Item -ItemType Directory -Force C:\Keys
   ```
2. Create the key. It asks for a password (remember it!) and your name:
   ```powershell
   & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v -keystore C:\Keys\prana-upload.jks -alias prana-upload -keyalg RSA -keysize 2048 -validity 10000
   ```
   If `keytool` isn't found, use the copy inside Android Studio, e.g. `"C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"`.
3. In the project folder, create a file named **`keystore.properties`**. It's already ignored by git, so it's never uploaded. Put this in it:
   ```properties
   storeFile=C:/Keys/prana-upload.jks
   storePassword=YOUR_PASSWORD
   keyAlias=prana-upload
   keyPassword=YOUR_PASSWORD
   ```
4. **Back up `prana-upload.jks` and the password** somewhere safe, such as a USB stick or a password manager. If you lose them you can ask Google to reset the key, but it's a hassle.

## Step 4 — Build the release file (.aab)

1. Merge the work into `main`. If **Releases** already has a draft of this version from before that merge, delete it: its
   `.aab` is out of date.
2. On GitHub, open **Actions → App Release → Run workflow**. Under **Use workflow from** choose **main**, enter version `1.1.0`, type **stable**, and tick **draft**.
3. When it is done, open **Releases**, then the draft, and download `androidApp-release.aab`.

Keep the release a draft until the Play listing is live: the app's **Share Prana** and **Check for updates** open the Play page.

> Always upload the file from App Release. It is signed with the upload key, and its version code is above 1000. A file built on your PC has version code 1, which Play refuses after a higher one.

Optional but recommended: also install the release version on your phone to check it works (Step 5 of [install-on-phone.md](../../guides/install-on-phone.md)). It has the same package as the Play version but another key, so uninstall it before you install Prana from Play. That deletes its data: make a backup first.

## Step 5 — Screenshots and the feature graphic (done)

These are ready, and listed in [store-listing.md](store-listing.md#graphics-checklist). Retake the screenshots when the screens change.

## Step 6 — Create the app in Play Console

1. **Play Console → Create app.**
   - App name: `Prana`
   - Package name: `com.shivavashi.prana` Check every letter: it can't be changed later, and it must match the `.aab`. Not `com.shivavashi.prana.dev`, which is the debug build. See the note on it at the end of this step.
   - Default language: English
   - App or game: **App**
   - Free or paid: **Free**
   - Tick the declarations, then **Create app**.
2. Open **Dashboard → Set up your app** and complete each task:

| Task | What to enter |
|---|---|
| **Privacy policy** | `https://shiva-vashi.github.io/Prana-App/` |
| **App access** | All functionality is available without special access |
| **Ads** | No, my app does not contain ads |
| **Content rating** | Fill the questionnaire: category **Utility/Productivity/Other**, and answer **No** to violence, etc. You'll likely get *Everyone / PEGI 3*. |
| **Target audience** | 13+ (choosing under-13 adds extra rules; the app is fine for all, but 13+ keeps it simple) |
| **News app** | No |
| **Data safety** | See the table below |
| **Government app** | No |
| **Financial features** | None |
| **Health apps** | **Stress Management, Relaxation, Mental Acuity**, for Breathe and Silence. No medical advice, no Health Connect. Keep the health note in the store description: Google's health policy asks for it. |
| **Store listing** | Paste from `docs/release/google-play/store-listing.md`, upload the icon, feature graphic and screenshots. Then **Manage translations**: add Hindi and Telugu from [store-listing-translations.md](store-listing-translations.md) |
| **Trader status** | [Every account must answer this](https://support.google.com/googleplay/android-developer/answer/17594752) by 1 February 2027, and a new one at once: are you a trader under EEA and UK law? The question is under **Manage account → Account details → About you**, and each app confirms it under **App content**. Decide for yourself: Google Play shows a trader's address and phone number to everyone |
| **App category** | Lifestyle; contact email shiva.vashi.hari@gmail.com |

**Data safety answers:**
- *Does your app collect or share any of the required user data types?* → **No**
- That is all. The questions about encryption and deletion only come after a Yes.
- This holds while the app has no internet permission, analytics, crash vendor, accounts or sync. If one is added, change the form before shipping it.

**Permissions**, if Google asks why. Update this list with each new one:

| Permission | Why |
|---|---|
| `VIBRATE` | Haptics for taps, counting and breathing, and the bell of a silence |
| `POST_NOTIFICATIONS` | The optional reminders and the bell of a silence; asked for only when one is turned on or started |
| `RECEIVE_BOOT_COMPLETED` | Sets the reminders and the bell again after a restart |
| `SCHEDULE_EXACT_ALARM` | The reminders and the bell on time; off until the user allows it. The restricted one is `USE_EXACT_ALARM`, which Prana doesn't use |

The [health policy](https://support.google.com/googleplay/android-developer/answer/16679511) asks for a "not a medical device" note. It is in the store text and on
the app's About page (`about_health`). Keep the two the same.

**Package name:** 1.0.0 was given out on GitHub as `com.shivavashi.prana`, so Play Console may ask you to prove that you own its signing key. You then sign an APK with the 1.0.0 key and upload it, so keep that key even if Google makes a new one for Play. See [Google's guide](https://developer.android.com/developer-verification/guides/google-play-console).

## Step 7 — Closed test (required for new personal accounts)

> With an organization account you may skip this, unless Play Console asks for it.

Google requires new personal developer accounts to run a **closed test with at least 12 testers for 14 days in a row** before going public.

1. **Testing → Closed testing → Create track.** Name it `Friends`.
2. **Testers:** create an email list of **15 or more** friends/family. Google counts only those who stay opted in for 14 days in a row, and needs 12 of them. They need Gmail or Google accounts, on Android phones.
3. **Create new release → upload** `androidApp-release.aab`.
   - When asked about **Play App Signing**, choose what you decided at the top of this page: the existing key keeps updates working for people who have the GitHub app, and **Use Google-generated key** doesn't.
   - Release name: `1.1.0`
   - Release notes: copy them from [store-listing.md](store-listing.md#release-notes-max-500), and the Hindi and Telugu ones from [store-listing-translations.md](store-listing-translations.md).
4. **Review → Start rollout.** Google reviews it, usually within 1–3 days.
5. Share the **opt-in link** from the track page with your testers. Each must open it, tap **Become a tester**, and install the app.
6. Testers keep it installed for **14 days**. Ask them for feedback (they can use **More → Send feedback**).

## Step 8 — Go live (production)

After 14 days, Play Console unlocks **Apply for production**.

1. Answer the short questions about your test.
2. **Production → Create new release.** Add the same or a newer `.aab`.
3. Choose a **staged rollout** (e.g. 10%, then 50%), then **Start rollout**.
4. Google reviews it, usually within a few days. 🎉 Your app is on the Play Store.
5. Raise the rollout to 100% after a few days if there are no crashes (**Play Console → Quality → Android vitals**).

---

## Releasing an update later

1. Make your changes, then raise the version in `gradle/libs.versions.toml`:
   - `appVersionName` → e.g. `1.1.1`
   - Leave `appVersionCode` alone. App Release sets a higher one by itself.
2. In `CHANGELOG.md`, move the items out of *Unreleased* into the new version.
3. Merge to `main`, run App Release and download the `.aab` (Step 4). It runs every check first.
4. Try the release build on a phone, and check that the Data safety answers and the store text still fit.
5. **Play Console → Internal testing**: upload it there first. Then promote it to **Production** with a staged rollout.

Crash reports in Play are readable without an upload, because the `.aab` holds the R8 mapping.

**Uploading automatically, later:** add a `PLAY_SERVICE_ACCOUNT_JSON` secret and a publish step (e.g. `r0adkll/upload-google-play`) to
App Release for the `internal` track, and keep production behind a manual approval.

## Google's next deadlines

Checked on 23 December 2026 against Google's [policy deadlines](https://support.google.com/googleplay/android-developer/table/12921780). Look there again before each release.

| From | What Google asks | Prana |
|---|---|---|
| 1 February 2027 | Trader status declared | ⚠️ yours to answer (Step 6) |
| 15 February 2027 | [Memory limits](https://support.google.com/googleplay/android-developer/answer/18852573), and optimized code in apps with more than 10 MB of it | ✅ 5 MB of code, optimized by R8. Memory is only measured once people use the app: see **Android vitals** |
| April 2027 | [Layouts that fill every screen](https://developer.android.com/blog/posts/google-play-adaptive-quality-standards) and keep their place when it is turned or unfolded | ✅ checked in foldable and landscape sizes |
| April 2027 | 3 foldable screenshots besides the phone ones | ✅ the `_foldable` ones in `docs/screenshots/` |
| August 2027 | Target Android 17 (API 37) | ✅ |

## Common problems

| Problem | Fix |
|---|---|
| *"Version code … has already been used"* | Run App Release again and upload its new `.aab`. |
| *"The release bundle needs the upload key"* | `bundleRelease` found no `keystore.properties`. Use App Release, or see Step 3. |
| *"The Android App Bundle was signed with the wrong key"* | You built without `keystore.properties`, or with a different `.jks`. Check Step 3. |
| *"Privacy policy URL is invalid"* | Open the link in a private browser window. It must load without logging in. |
| *"This App Bundle contains native code, and you've not uploaded debug symbols"* | Only a warning, so go on. The one native file (`libandroidx.graphics.path.so`) comes from Google's AndroidX, already without symbols. |
| App rejected for metadata | Avoid words like "best" or "#1", and don't use other apps' names in the listing. |
