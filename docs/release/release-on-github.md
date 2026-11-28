# Release Prana on GitHub (APK anyone can install)

People download **Prana.apk** from the repo's Releases page and install it. No Play Store, no developer account, no test period.

- Download page (always the newest): **https://github.com/shiva-vashi/Prana-App/releases/latest**
- Direct file: **https://github.com/shiva-vashi/Prana-App/releases/latest/download/Prana.apk**

The app's **More → Share Prana** and **More → Check for updates**, and the group share page, all point to the download page.

---

## One-time setup (~15 minutes)

### 1. Create your signing key

Every release must be signed with **the same key**. Android only installs an update over the old app if the key matches, so if you lose the key, people have to uninstall (losing their counts) to get new versions.

In PowerShell:

```powershell
New-Item -ItemType Directory -Force C:\Keys
```
```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore C:\Keys\prana-upload.jks -alias prana-upload -keyalg RSA -keysize 2048 -validity 10000
```

It asks for a password (use one password for both prompts) and your name. **Back up `C:\Keys\prana-upload.jks` and the password**, for example in a password manager and on a USB stick.

### 2. Give GitHub the key (as secrets)

GitHub builds the APK, so it needs the key. Secrets are encrypted and never shown in logs, even in a public repo.

1. Turn the key file into text and copy it:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Keys\prana-upload.jks")) | Set-Clipboard
   ```
2. On github.com open **shiva-vashi/Prana-App → Settings → Secrets and variables → Actions → New repository secret**, and add these four:

   | Name | Value |
   |---|---|
   | `KEYSTORE_BASE64` | Paste (the text you just copied) |
   | `KEYSTORE_PASSWORD` | Your key password |
   | `KEY_ALIAS` | `prana-upload` |
   | `KEY_PASSWORD` | Your key password (same one) |

### 3. (Optional) Sign local release builds too

To build signed release files on your PC, create **`keystore.properties`** in the project folder (git ignores it):

```properties
storeFile=C:/Keys/prana-upload.jks
storePassword=YOUR_PASSWORD
keyAlias=prana-upload
keyPassword=YOUR_PASSWORD
```

---

## Each release (~5 minutes, then GitHub builds for ~10–15 minutes)

1. Raise the version in `gradle/libs.versions.toml`: `appVersionName` → e.g. `1.0.1`. (GitHub sets the version code itself, so updates always install over the old version.)
2. Add a line to `CHANGELOG.md`, commit and push.
3. Tag the release and push the tag. The tag must start with `v` and should match the version:
   ```powershell
   git tag v1.0.1
   ```
   ```powershell
   git push origin v1.0.1
   ```
4. Watch it on github.com → **Actions → Release**. When it's green, the release appears under **Releases** with **Prana.apk** attached.

If it fails at *Check the signing secrets are set*, add the secrets from step 2.

---

## How people install it

Send them **https://github.com/shiva-vashi/Prana-App/releases/latest** (or use **More → Share Prana** in the app).

1. On the phone, open the link and tap **Prana.apk** under *Assets*.
2. Open the downloaded file. Android asks to allow **Install unknown apps** for the browser (or Files app) once. Allow it, go back, and tap **Install**.
3. If **Play Protect** warns that it doesn't recognise the app, tap **More details → Install anyway**. This is normal for apps not from the Play Store.

**Updates:** open **More → Check for updates** in the app, download the newer Prana.apk, and install it over the old one. Counts and groups are kept.

> The release app (`com.shivavashi.prana`) is separate from the test app you install from your PC (`com.shivavashi.prana.dev`). Both can be on one phone; they don't share counts.

---

## Common problems

| Problem | Fix |
|---|---|
| *"App not installed"* / *"package conflicts"* when updating | The new APK was signed with a different key. Always use the same `prana-upload.jks`. If the key really changed, uninstall the old app first (counts are lost). |
| Release workflow fails at the quality gate | Run `.\gradlew.bat ktlintCheck detekt test` on your PC, fix what fails, push, then delete and re-push the tag: `git tag -d v1.0.1`, `git push origin :v1.0.1`, tag again. |
| Download link shows "404" | No release has been published yet, or the newest one has no Prana.apk. Check **Releases** on GitHub. |
