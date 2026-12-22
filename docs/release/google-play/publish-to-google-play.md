# Publish Prana to Google Play — First-Time Guide

> **Planned.** You need a developer account and, for a personal account, a 14-day closed test with 12+ testers.
>
> **Prana 1.0.0 is already out on GitHub, so decide about the key before Steps 3 and 7:**
> - Don't create a new key in Step 3 if you still have the one that signed 1.0.0. Use that one.
> - In Step 7, **Use Google-generated key** signs the Play app differently from the GitHub app. People who have the GitHub app then can't update to the Play one: they must back up, uninstall and restore. To avoid that, give Play App Signing the existing key instead. This is hard to change after the first release.

Everything from "I have the app on my phone" to "anyone can install it from the Play Store", in order. Plan on **an afternoon of work**, then **about 2–3 weeks of waiting** (Google requires a 14-day test for new personal accounts, see Step 7).

> You'll do the Play Console steps yourself in a browser. Every file and text you need is already in this project.

---

## Before you start: what's ready

| Item | Where | Status |
|---|---|---|
| App version 1.0.0 | `gradle/libs.versions.toml` | ✅ |
| App icon (in-app + 512 px) | `docs/release/google-play/play-icon-512.png` | ✅ |
| Store text | `docs/release/google-play/store-listing.md` | ✅ |
| Privacy policy text | `docs/privacy-policy.md` | ✅ needs hosting (Step 2) |
| Feedback / Privacy / About pages | In the app: **≡ More** | ✅ |
| Screenshots + feature graphic | — | ❌ you'll make these (Step 5) |
| Upload key | — | ❌ you'll make this (Step 3) |

---

## Step 1 — Create a Google Play developer account (one time)

1. Go to **play.google.com/console** and sign in with the Google account you want to own the app. It can be **shiva.vashi.hari@gmail.com**.
2. Choose **Yourself** (personal account).
3. Pay the **one-time US$25** fee.
4. Verify your identity. Google asks for ID and may take a few days.
5. Verify a phone number and the contact email.

> A personal account shows your **legal name** as the developer on the Play Store.

## Step 2 — Put the privacy policy online (free, ~2 minutes)

Google needs a public web link. This repo is public, so GitHub Pages can serve it straight from the `docs` folder:

1. On github.com, open **shiva-vashi/Prana-App → Settings → Pages**.
2. Under *Build and deployment*, choose **Deploy from a branch**, pick **main** and **/docs**, then **Save**.
3. Wait 1–2 minutes, then open **https://shiva-vashi.github.io/Prana-App/**. You should see the privacy policy (`docs/privacy-policy.md`).

The same site also hosts **`docs/g.html`**, the page group share links open (**https://shiva-vashi.github.io/Prana-App/g.html**). It hands the link to the app, so tapping a shared group offers to add it.

Both links are built into the app: `PRIVACY_URL` in `feature/counter/src/commonMain/kotlin/com/shivavashi/prana/feature/counter/more/AppInfo.kt` and `WEB_PAGE` in `core/model/src/commonMain/kotlin/com/shivavashi/prana/model/GroupShare.kt`. If you ever rename the repo, change both.

## Step 3 — Create your upload key (one time, keep it safe!)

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

```powershell
cd "D:\Work\Orgs\shiva-vashi\Prana App"
```
```powershell
.\gradlew.bat :androidApp:bundleRelease
```

Your file is here:
`androidApp\build\outputs\bundle\release\androidApp-release.aab`

Optional but recommended: also install the release version on your phone to check it works (Step 5 of [install-on-phone.md](../../setup/install-on-phone.md), using `installRelease` instead of `installDebug`). It shows up as a second Prana app, next to the test version.

## Step 5 — Make screenshots and the feature graphic

- **Screenshots (2–8):** on your phone, press **Power + Volume down**. Good shots: the count list with a group, Big Plus, Big Minus, a group with days left, and night mode.
- **Feature graphic (1024 × 500):** make it free on canva.com. Use a saffron (#FF9933) background, `docs/release/google-play/play-icon-512.png`, and the text "Prana – Japa Counter".

## Step 6 — Create the app in Play Console

1. **Play Console → Create app.**
   - App name: `Prana – Japa Counter`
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
| **Health** | No health features |
| **Store listing** | Paste from `docs/release/google-play/store-listing.md`, upload the icon, feature graphic and screenshots |
| **App category** | Lifestyle; contact email shiva.vashi.hari@gmail.com |

**Data safety answers:**
- *Does your app collect or share any of the required user data types?* → **No**
- *Is all user data encrypted in transit?* → not applicable (nothing is sent)
- *Do you provide a way to request data deletion?* → users delete data in the app or by uninstalling

## Step 7 — Closed test (required for new personal accounts)

Google requires new personal developer accounts to run a **closed test with at least 12 testers for 14 days in a row** before going public.

1. **Testing → Closed testing → Create track.** Name it `Friends`.
2. **Testers:** create an email list of **12 or more** friends/family. They need Gmail or Google accounts, on Android phones.
3. **Create new release → upload** `androidApp-release.aab`.
   - When asked about **Play App Signing**, choose **Use Google-generated key** (recommended).
   - Release name: `1.0.0`
   - Release notes: `First release.`
4. **Review → Start rollout.** Google reviews it, usually within 1–3 days.
5. Share the **opt-in link** from the track page with your testers. Each must open it, tap **Become a tester**, and install the app.
6. Testers keep it installed for **14 days**. Ask them for feedback (they can use **More → Send feedback**).

## Step 8 — Go live (production)

After 14 days, Play Console unlocks **Apply for production**.

1. Answer the short questions about your test.
2. **Production → Create new release.** Add the same or a newer `.aab`.
3. Choose a **staged rollout** (e.g. 20%), then **Start rollout**.
4. Google reviews it, usually within a few days. 🎉 Your app is on the Play Store.
5. Raise the rollout to 100% after a few days if there are no crashes (**Play Console → Quality → Android vitals**).

---

## Releasing an update later

1. Make your changes, then raise the version in `gradle/libs.versions.toml`:
   - `appVersionName` → e.g. `1.0.1`
   - `appVersionCode` → **always +1** (e.g. `2`). Play rejects a file with a code it has seen before.
2. Add a line to `CHANGELOG.md`.
3. Build: `.\gradlew.bat :androidApp:bundleRelease`
4. **Play Console → Production → Create new release**, upload, then roll out.

## Common problems

| Problem | Fix |
|---|---|
| *"Version code 1 has already been used"* | Increase `appVersionCode` (Updating, step 1). |
| *"The Android App Bundle was signed with the wrong key"* | You built without `keystore.properties`, or with a different `.jks`. Check Step 3. |
| *"Privacy policy URL is invalid"* | Open the link in a private browser window. It must load without logging in. |
| App rejected for metadata | Avoid words like "best" or "#1", and don't use other apps' names in the listing. |
