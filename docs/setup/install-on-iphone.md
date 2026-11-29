# Install Prana on Your iPhone

Put the app on your own iPhone straight from this project, using a **free Apple ID**. No App Store, no TestFlight, no paid developer account. About 15 minutes the first time, about 1 minute after that.

> **The catch with a free Apple ID:** the app stops opening after **7 days**. Plug the iPhone in and press Run in Xcode again to refresh it. Your counts are kept. A free Apple ID can also have at most **3 of your own apps** on a device at once.

---

## What you need

- ✅ A Mac with this project already building. If not, run `./deployments/setup/setup.sh` first (see [macos-setup.md](macos-setup.md)).
- ✅ An iPhone (or iPad) on **iOS 16 or newer**, and a cable to connect it to the Mac.
- ✅ An Apple ID (the one you use for the App Store is fine).

---

## Step 1 — Add your Apple ID to Xcode (one time)

1. Open the project: `open iosApp/iosApp.xcodeproj`
2. In the menu bar: **Xcode → Settings… → Accounts**.
3. Click **+** at the bottom left → **Apple ID** → sign in.
4. Close the Settings window.

## Step 2 — Set signing to your Personal Team (one time)

1. In the left sidebar, click the blue **iosApp** project icon at the top.
2. Under **Targets**, pick **iosApp**, then open the **Signing & Capabilities** tab.
3. Leave **Automatically manage signing** ticked.
4. Set **Team** to **Your Name (Personal Team)**.

If Xcode says the bundle identifier **com.shivavashi.prana** "is not available", someone else's Apple ID has it. Change **Bundle Identifier** to something unique, such as `com.shivavashi.prana.yourname`.

### Keep your team ID out of git

Picking a Team makes Xcode write your team ID (e.g. `DEVELOPMENT_TEAM = AB12CD34EF`) into `iosApp/iosApp.xcodeproj/project.pbxproj`. Move it to a local file instead, so it's never committed:

1. Create `iosApp/Signing.local.xcconfig` (gitignored) with one line: `DEVELOPMENT_TEAM = AB12CD34EF`, using your own ID.
2. Undo Xcode's change to the project file: `git checkout -- iosApp/iosApp.xcodeproj/project.pbxproj`

The committed `iosApp/Signing.xcconfig` reads the local file, so Xcode keeps signing with your team.

## Step 3 — Connect the iPhone and turn on Developer Mode (one time)

1. Unlock the iPhone and plug it into the Mac. Tap **Trust** on the iPhone if asked, and enter its passcode.
2. In Xcode's device menu at the top (next to the **iosApp** scheme), pick your iPhone. Xcode may spend a few minutes "preparing" it the first time.
3. On the iPhone: **Settings → Privacy & Security → Developer Mode** → turn it **on**. The iPhone restarts. After it restarts, tap **Turn On** and enter your passcode.
   - Developer Mode only appears in Settings after the iPhone has been connected to Xcode once.

## Step 4 — Run

1. In Xcode, press **⌘R** (or the ▶ button).
2. The first build takes a few minutes: Gradle compiles the shared Kotlin code before Xcode builds the app.
3. Xcode installs the app. The first time, it can't open it yet; you'll see *"Untrusted Developer"*.

## Step 5 — Trust yourself as a developer (one time)

1. On the iPhone: **Settings → General → VPN & Device Management**.
2. Under **Developer App**, tap your Apple ID → **Trust "Apple Development: …"** → **Trust**.
3. Open **Prana** from the home screen, or press **⌘R** in Xcode again.

---

## Every 7 days

When Prana stops opening (it shows "no longer available"), refresh it:

1. Plug the iPhone into the Mac and open `iosApp/iosApp.xcodeproj`.
2. Pick the iPhone in the device menu and press **⌘R**.

Your counts and groups stay. Only the signature is renewed.

---

## Troubleshooting

**"Could not launch iosApp" / "Untrusted Developer"**
Do Step 5.

**"No Account for Team" or "Signing requires a development team"**
Do Steps 1 and 2.

**"Failed to register bundle identifier"**
Change the Bundle Identifier as described in Step 2.

**"Maximum number of apps for free development profiles"**
A free Apple ID allows 3 of your own apps per device. Delete one you built earlier from the iPhone, then run again.

**The iPhone isn't in Xcode's device menu**
Unlock it, re-plug the cable and tap **Trust**. In Xcode: **Window → Devices and Simulators** shows whether the Mac sees it.

**Build fails in "Compile Kotlin Framework"**
Run `./deployments/setup/setup.sh` again; it checks the JDK and Android SDK the Kotlin build needs. The full Gradle error is in Xcode's **Report navigator** (⌘9), under the latest build.

**Group links (`prana://group?...`) don't open the app**
Install the app first. Links open Prana only once it's on the phone.
