# Release Prana on GitHub (APK anyone can install)

People download **Prana.apk** from the repo's Releases page and install it. No Play Store, no developer account, no test period.

- Download page (always the newest): **https://github.com/shiva-vashi/Prana-App/releases/latest**
- Direct file: **https://github.com/shiva-vashi/Prana-App/releases/latest/download/Prana.apk**

The app's **More → Share Prana** and **More → Check for updates**, and the group share page, all point to the download page.

**How it works:** there are two kinds of release.

- **App release** (with `Prana.apk`): run **Actions → App Release** ([workflow](../../.github/workflows/app-release.yml)). It runs the checks, builds and signs `Prana.apk`, tags the commit and publishes the release.
- **Code release** (source code only): run **Actions → Code Release** ([workflow](../../.github/workflows/code-release.yml)). It takes the same inputs as App Release, runs the checks, tags the commit `code-v<version>` and publishes a release with just GitHub's source zip and tarball. It builds no app and is not marked *latest*, so the download links above keep pointing at the newest app release.

---

## First time only (~20 minutes)

- [ ] 1. Create the signing key
- [ ] 2. Back up the key and its password
- [ ] 3. Add the 4 secrets on GitHub
- [ ] 4. Publish the first release (`v1.0.0`)
- [ ] 5. Check it and install it on a phone

### 1. Create the signing key

**Why:** Android only installs signed apps, and only installs an *update* if it's signed with the **same key** as the first version. This key is Prana's permanent identity.

1. Make a folder outside the project:
   ```powershell
   New-Item -ItemType Directory -Force C:\Keys
   ```
2. Find `keytool` (it comes with Java / Android Studio):
   ```powershell
   Get-ChildItem "C:\Program Files" -Recurse -Filter keytool.exe -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName
   ```
3. Create the key, using the path step 2 printed:
   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore C:\Keys\prana-upload.jks -alias prana-upload -keyalg RSA -keysize 2048 -validity 10000
   ```
   It asks for a **password** (choose a strong one; use it for every prompt) and your name and location.

### 2. Back up the key and its password

> ⚠️ If the key or password is lost, Prana can **never be updated** on anyone's phone again. They would have to uninstall it, losing their counts.

- Copy `C:\Keys\prana-upload.jks` to at least two places (e.g. a USB stick and a password manager or private cloud drive).
- Save the password in a password manager.
- **Never** put the key file in this repo (it's public).

### 3. Add the 4 secrets on GitHub

**Why:** GitHub builds the APK on its own computers, so it needs the key. Secrets are encrypted: nobody can read them back, and they never appear in logs.

1. Turn the key file into text and copy it to the clipboard:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Keys\prana-upload.jks")) | Set-Clipboard
   ```
2. Open https://github.com/shiva-vashi/Prana-App/settings/secrets/actions and click **New repository secret** for each:

   | Name | Value |
   |---|---|
   | `KEYSTORE_BASE64` | Paste (from step 3.1) |
   | `KEYSTORE_PASSWORD` | Your key password |
   | `KEY_ALIAS` | `prana-upload` |
   | `KEY_PASSWORD` | Your key password |

### 4. Publish the first release

The version is already `1.0.0`. Make sure everything is committed and pushed, then open **Actions → App Release → Run workflow**, enter `1.0.0`, pick `stable` and `main`, and run it.

Follow it at https://github.com/shiva-vashi/Prana-App/actions (about 10–15 minutes).

### 5. Check it and install it on a phone

- The **App Release** run is green.
- https://github.com/shiva-vashi/Prana-App/releases/latest shows **v1.0.0** with **Prana.apk**.
- Install it on a phone (see [How people install it](#how-people-install-it)).
- In the app, **≡ More → Check for updates** opens the release page.

### Optional: sign release builds on your PC too

Create **`keystore.properties`** in the project folder (git ignores it):

```properties
storeFile=C:/Keys/prana-upload.jks
storePassword=YOUR_PASSWORD
keyAlias=prana-upload
keyPassword=YOUR_PASSWORD
```

---

## Every release after that (~5 minutes, then ~10–15 minutes of building)

1. Raise `appVersionName` in `gradle/libs.versions.toml` (e.g. `1.0.1`). GitHub sets the version code itself (the App Release run number plus 1000, above any code used for v1.0.0), so updates always install over the old version.
2. Add a line to `CHANGELOG.md`, commit and push.
3. Open **Actions → App Release → Run workflow**, enter the version (e.g. `1.0.1`, matching `appVersionName`), pick `stable` or `prerelease` and the branch (stable releases only from `main`), and run it. The [App Release workflow](../../.github/workflows/app-release.yml) checks the version, runs the checks, builds and signs **Prana.apk**, creates the `v1.0.1` tag and publishes the release. Its notes come from the matching `## [1.0.1]` section of `CHANGELOG.md` (or `## [Unreleased]`); you can add a title, extra notes, or save it as a draft.
4. When it is green, the new release with **Prana.apk** is under **Releases**.

**Code release only (no app):** run **Actions → Code Release → Run workflow** with the same inputs (version, `stable` or `prerelease`, branch, optional title, notes and draft, plus *generate notes* to append GitHub's list of merged PRs). It runs the checks, creates a **`code-v<version>`** tag (e.g. `code-v1.0.1`) and publishes a release titled **v1.0.1 (source)** with only the source code, never marked *latest*. App releases keep the `v<version>` tags. A version can have both: e.g. `code-v1.0.0` alongside the `v1.0.0` app release. Code releases are for small fixes that don't need a new app version, so a **stable** code release may carry a suffix (e.g. `1.0.1-a` → `code-v1.0.1-a`). App Release stays strict: stable versions have no suffix and must match `appVersionName`, because every app release tells users a new version is out.

---

## How people install it

Send them **https://github.com/shiva-vashi/Prana-App/releases/latest** (or use **More → Share Prana** in the app).

1. On the phone, open the link and tap **Prana.apk** under *Assets*.
2. Open the downloaded file. Android asks to allow **Install unknown apps** for the browser (or Files app) once. Allow it, go back, and tap **Install**.
3. If **Play Protect** warns that it doesn't recognise the app, tap **More details → Install anyway**. This is normal for apps not from the Play Store.

**Updates:** **More → Check for updates** in the app, download the newer Prana.apk, and install it over the old one. Counts and groups are kept.

> The release app (`Prana`) is separate from the test app you install from your PC (`prana-debug`). Both can be on one phone; they don't share counts.

---

## Common problems

| Problem | Fix |
|---|---|
| Run fails at *Check the signing secrets are set* | One of the 4 secrets is missing or misspelled (first-time step 3). |
| Run fails at *Full quality gate* | Run `.\gradlew.bat ktlintCheck detekt test` on your PC, fix, push, and run **App Release** again. |
| Phone says *App not installed* / *package conflicts* on an update | The APK was signed with a different key. Always use the same `prana-upload.jks`. If the key really changed, uninstall the old app first (counts are lost). |
| Download link shows "404" | No release yet, or the newest one has no Prana.apk. Check **Releases** on GitHub. |
