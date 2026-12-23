# Install Prana on Your Android Phone

A first-time, step-by-step guide to putting the app on your own phone straight from this project. Takes about 10 minutes the first time, and about 1 minute after that.

> **What you'll install:** the *release* build, **com.shivavashi.prana**. The debug build (`com.shivavashi.prana.dev`) stays on the emulator.
>
> The Play Store version has the same package but another key, so the phone keeps only one of them. Before you change from one to the other, make a backup in Prana: the old one must be uninstalled, **which deletes its data**.

---

## What you need

- ✅ An Android phone running **Android 12 or newer**. To check, open **Settings → About phone → Android version**.
- ✅ A **USB cable that carries data**. Some cheap cables only charge. If the phone isn't detected later, try a different cable first.
- ✅ This project on your PC, already building. If you've run the emulator before, you're set. If not, see [setup.md](setup.md) first.

---

## Step 1 — Turn on Developer options (one time)

Android hides the developer settings until you unlock them.

1. Open **Settings** on your phone.
2. Go to **About phone**. It's usually at the very bottom of Settings.
   - On Pixel: **Settings → About phone**, then scroll to the bottom
   - On Samsung: **Settings → About phone → Software information**
   - On Xiaomi/Redmi: **Settings → About phone**
3. Find **Build number** (on Xiaomi it's **MIUI version** or **OS version**).
4. **Tap it 7 times.** You'll see a countdown, then *"You are now a developer!"*
5. If asked, enter your phone's PIN.

## Step 2 — Turn on USB debugging (one time)

1. Go back to **Settings**.
2. Open **System → Developer options**. On Samsung it's at the bottom of **Settings**.
3. Turn on **USB debugging**, then tap **OK**.
4. **Xiaomi/Redmi/POCO only:** also turn on **Install via USB**. This may ask you to sign in to a Mi account, and needs a SIM card in the phone.
5. **Samsung (One UI 6 or newer) only:** go to **Settings → Security and privacy → Auto Blocker** and turn it **off**. While it's on, it blocks USB debugging and app installs from a PC. You can turn it back on when you're done.

## Step 3 — Connect the phone

1. Unlock the phone and plug it into the PC with the USB cable.
2. A popup appears on the phone: **"Allow USB debugging?"**
   - Tick **Always allow from this computer**.
   - Tap **Allow**.
3. If the phone asks what the USB connection is for, choose **File transfer**. On some phones this is what makes debugging work.

## Step 4 — Check the PC can see the phone

Open **PowerShell** and run:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
```

You should see something like:

```
List of devices attached
R58M12ABCDE    device
```

| What you see | What it means |
|---|---|
| `device` | ✅ Ready. Go to Step 5. |
| `unauthorized` | Look at the phone and tap **Allow** on the popup. If no popup appears, unplug and replug. |
| Nothing listed | See [Troubleshooting](#troubleshooting). |
| `emulator-5554` too | The emulator is also running. That's fine; Step 5 picks your phone. |

## Step 5 — Build and install

In PowerShell, go to the project folder:

```powershell
cd "D:\Work\Orgs\shiva-vashi\Prana App"
```

Build the release app:

```powershell
.\gradlew.bat :androidApp:assembleRelease
```

Install it. Replace `R58M12ABCDE` with your phone's ID from Step 4, so it can't land on another device:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s R58M12ABCDE install -r androidApp\build\outputs\apk\release\androidApp-release.apk
```

Wait for **`BUILD SUCCESSFUL`** and then **`Success`**.

- The **first build can take 5–10 minutes** while it downloads tools. Later builds take under a minute.
- **Keep the phone unlocked** while it installs.
- Watch the phone for a popup:
  - **"Blocked by Play Protect"** or **"Unsafe app blocked"**: tap **More details → Install anyway**. Google shows this for any app that didn't come from the Play Store. It's your own app, so it's safe.
  - **"Install via USB?"** (Xiaomi, Oppo, Vivo): tap **Install** within 10 seconds, or the install fails.

## Step 6 — Open the app

The **Prana** icon (a white ॐ on saffron) is now in your app drawer. Swipe up from the home screen to see all apps, then tap it. To keep it handy, long-press the icon and drag it to your home screen.

Or launch it from the PC:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s R58M12ABCDE shell monkey -p com.shivavashi.prana -c android.intent.category.LAUNCHER 1
```

🎉 **Done!**

---

## Updating to a newer version later

1. Plug the phone in (USB debugging stays on).
2. Run Step 5 again.

**Your counts and groups are kept.** The update installs over the old app, and the database upgrades itself.

> ⚠️ **Uninstalling the app deletes all your counts and groups.** To update, just reinstall over the top. Never uninstall first.

---

## Shortcut: one-command install with `secrets.json`

Instead of typing long adb commands, save your phone's details once and use the helper script.

1. In the project folder, copy the example file:
   ```powershell
   Copy-Item secrets.example.json secrets.json
   ```
2. Open `secrets.json` and fill in your values:

   | Field | Where to find it |
   |---|---|
   | `name` | Any name, e.g. `Pixel 10 Pro XL` |
   | `usbSerial` | The ID from `adb devices` (Step 4), e.g. `ABC123XYZ` |
   | `ip` | The phone's IPv4 address from **Wireless debugging**, e.g. `192.168.1.23` |
   | `pairPort`, `pairCode` | From **Pair device with pairing code**. Both change every time the popup opens. |
   | `connectPort` | The port under **IP address & Port** on the main Wireless debugging screen. It's **not** the pairing port. |

   > 🔒 `secrets.json` is **gitignored**: it stays on your PC and is never committed. Only `secrets.example.json` is in the repo.

3. Install (uses Wi-Fi if connected, otherwise USB):
   ```powershell
   .\deployments\phone\phone.ps1 install
   ```

Other commands: `phone.ps1 pair`, `phone.ps1 connect`, `phone.ps1 status`.

If PowerShell says scripts are disabled, run this once:
```powershell
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
```

---

## Optional: install without a cable (Wi-Fi)

Needs **Android 11 or newer**. Your phone and PC must be on the **same Wi-Fi**.

**First time: pair (once per PC)**

1. On the phone, open **Developer options → Wireless debugging** and turn it on. Tap **Allow** if it asks about this network.
2. Tap **Pair device with pairing code**. It shows an **IP address & Port** (e.g. `192.168.1.23:45263`) and a **6-digit code**.
   - Use the **IPv4** address (`10.x.x.x` or `192.168.x.x`), not a long IPv6 one.
   - **Keep this popup open** until pairing finishes. Closing it cancels the code.
3. Put the IP, port and code in `secrets.json` (`ip`, `pairPort`, `pairCode`), then run:
   ```powershell
   .\deployments\phone\phone.ps1 pair
   ```
   Or without the script (note the `&` at the start):
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" pair 192.168.1.23:45263 123456
   ```
   You should see **Successfully paired**.

**Every time: connect, then install**

4. On the main **Wireless debugging** screen, read **IP address & Port** (e.g. `192.168.1.23:41235`). Put that port in `connectPort` in `secrets.json`, then:
   ```powershell
   .\deployments\phone\phone.ps1 connect
   ```
   ```powershell
   .\deployments\phone\phone.ps1 install
   ```

The connect port can change when Wi-Fi or the phone restarts. If `connect` fails, check the port again and update `secrets.json`.

**Not sure which port is which?** With the pairing popup open, run:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" mdns services
```
`_adb-tls-pairing` is the **pair** port, and `_adb-tls-connect` is the **connect** port.

**Wi-Fi problems**

| Error | Fix |
|---|---|
| `Unexpected token 'pair'` | The command is missing the `&` at the start. |
| `adb.exe is not recognized` | Type the command fresh instead of pasting it, or use `phone.ps1`. |
| `protocol fault (couldn't read status message)` | You used the **connect** port instead of the **pairing** port, or the popup closed. Run `adb mdns services` while the popup is open: the `_adb-tls-pairing` line shows the right pairing port. |
| `failed to connect` | You used the pairing port. Use the port from the main Wireless debugging screen. |
| Nothing happens | Check the phone and PC are on the same Wi-Fi, and that it's not guest Wi-Fi. |

---

## Troubleshooting

**Phone not listed in `adb devices`**
- Try another cable, or another USB port. Ports on the back of a desktop are the most reliable.
- Unlock the phone and look for the **Allow USB debugging?** popup.
- Change the USB mode to **File transfer** from the notification shade.
- Restart adb:
  ```powershell
  & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" kill-server
  ```
  ```powershell
  & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
  ```
- Samsung on older Windows may need the **Samsung USB Driver** from Samsung's developer site.

**`more than one device/emulator`**
Add `-s` and your phone's ID after `adb.exe`, as in Step 5.

**`INSTALL_FAILED_UPDATE_INCOMPATIBLE`**
A copy signed with another key is already on the phone: from the Play Store or a different PC. Make a backup in Prana first. Then uninstall that copy, **which deletes its data**:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s R58M12ABCDE uninstall com.shivavashi.prana
```

**`INSTALL_FAILED_USER_RESTRICTED` (Xiaomi)**
Turn on **Install via USB** (Step 2). Also watch the phone for an install-confirmation popup and tap **Install**.

**App installs but closes immediately**
Grab the crash log and share it:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" logcat -d -b crash
```

**Two Prana icons on the phone**
An older version of this guide installed the test version (`com.shivavashi.prana.dev`) next to the release version (`com.shivavashi.prana`). They are separate apps with separate counts. To keep the test version's counts, back up there (**More → Back up and restore**) and restore that file in the release version. **Restoring replaces everything already in the release version**, so only do it if that one has nothing you want to keep. Then remove the test version from the phone's app settings. Uninstalling deletes that copy's counts.

**Install hangs at `Installing APK`, or fails with `INSTALL_FAILED_ABORTED`**
The phone is waiting for you. Unlock it and accept the install popup (see Step 5). On Samsung, check that Auto Blocker is off (Step 2).

**No click sound**
The click plays at your phone's **ring/system volume**. Turn the ring volume up and make sure the phone isn't on silent.

**No vibration**
Turn on **Settings → Sound and vibration → Touch feedback** (or **Vibration and haptics**), and check that haptics are on in Prana's settings.

---

## When you're finished

It's safe to leave USB debugging on. For extra safety you can turn it off in **Developer options**. Turn it back on (Step 2) next time you install.
