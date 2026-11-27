# Install Prana on Your Android Phone

A first-time, step-by-step guide to putting the app on your own phone straight from this project. Takes about 10 minutes the first time, and about 1 minute after that.

> **What you'll install:** the *debug* build, called **com.shivavashi.prana.dev**. It sits next to any Play Store version, so the two never clash.

---

## What you need

- ✅ An Android phone running **Android 7.0 or newer**
- ✅ A **USB cable that carries data**. Some cheap cables only charge. If the phone isn't detected later, try a different cable first.
- ✅ This project on your PC, already building. If you've run the emulator before, you're set. If not, see [setup.md](setup.md) first.

---

## Step 1 — Turn on Developer options (one time)

Android hides the developer settings until you unlock them.

1. Open **Settings** on your phone.
2. Go to **About phone**.
   - On Samsung: **Settings → About phone → Software information**
   - On Xiaomi/Redmi: **Settings → About phone**
3. Find **Build number** (on Xiaomi it's **MIUI version** or **OS version**).
4. **Tap it 7 times.** You'll see a countdown, then *"You are now a developer!"*
5. If asked, enter your phone's PIN.

## Step 2 — Turn on USB debugging (one time)

1. Go back to **Settings**.
2. Open **System → Developer options**. On Samsung it's at the bottom of **Settings**.
3. Turn on **USB debugging**, then tap **OK**.
4. **Xiaomi/Redmi/POCO only:** also turn on **Install via USB**. This may ask you to sign in to a Mi account.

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

If **only your phone** is connected (no emulator running):

```powershell
.\gradlew.bat :composeApp:installDebug
```

If the **emulator is running too**, tell it which device to use. Replace `R58M12ABCDE` with your phone's ID from Step 4:

```powershell
$env:ANDROID_SERIAL = "R58M12ABCDE"; .\gradlew.bat :composeApp:installDebug
```

Wait for **`BUILD SUCCESSFUL`** and **`Installed on 1 device.`**

## Step 6 — Open the app

The **Prana** icon is now in your app drawer. Tap it.

Or launch it from the PC:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell monkey -p com.shivavashi.prana.dev -c android.intent.category.LAUNCHER 1
```

🎉 **Done!**

---

## Updating to a newer version later

1. Plug the phone in (USB debugging stays on).
2. Run Step 5 again.

**Your counts and groups are kept.** The update installs over the old app, and the database upgrades itself.

> ⚠️ **Uninstalling the app deletes all your counts and groups.** To update, just reinstall over the top. Never uninstall first.

---

## Optional: install without a cable (Wi-Fi)

Needs **Android 11 or newer**. Your phone and PC must be on the **same Wi-Fi**.

1. On the phone, open **Developer options → Wireless debugging** and turn it on.
2. Tap **Pair device with pairing code**. It shows an **IP:port** and a **6-digit code**.
3. On the PC, pair using the IP:port and code shown:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" pair 192.168.1.23:37099
   ```
   Enter the 6-digit code when asked.
4. Back on the **Wireless debugging** screen, note the IP:port under **IP address & Port**. It's different from the pairing one. Connect to it:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" connect 192.168.1.23:41235
   ```
5. Run Step 5.

You only pair once. After that, just do step 4 again each time; the port can change.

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
Use the `$env:ANDROID_SERIAL = "..."` command from Step 5, or close the emulator.

**`INSTALL_FAILED_UPDATE_INCOMPATIBLE`**
A copy signed on a different PC is already on the phone. You must uninstall it first, **which deletes its data**:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" uninstall com.shivavashi.prana.dev
```

**`INSTALL_FAILED_USER_RESTRICTED` (Xiaomi)**
Turn on **Install via USB** (Step 2). Also watch the phone for an install-confirmation popup and tap **Install**.

**App installs but closes immediately**
Grab the crash log and share it:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" logcat -d -b crash
```

**No click sound**
The click plays at your phone's **ring/system volume**. Turn the ring volume up and make sure the phone isn't on silent.

---

## When you're finished

It's safe to leave USB debugging on. For extra safety you can turn it off in **Developer options**. Turn it back on (Step 2) next time you install.
