<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/motekey-logo-dark.svg">
  <img src="assets/motekey-logo.svg" alt="motekey" width="420">
</picture>

**Hotkeys for your TV remote.** motekey changes which app opens when you press the app buttons (Netflix, Prime Video, YouTube and so on) on a (TCL) Google TV remote.

Press TCL Channel, get Stremio. Press YouTube, get SmartTube. No root needed.

## Works with

Tested on one TV so far: **TCL 50C6K** (Android 14) with the **RC833A** Bluetooth remote. Other TCL models may use the same button codes, but they are untested.

| Button | Key code |
|---|---|
| Netflix | 4062 |
| Prime Video | 4099 |
| YouTube | 190 |
| Media Player | 4057 |
| TCL Channel | 4020 |
| Disney+ | 4141 |

## Install

You need a Windows PC with `adb` ([Platform-Tools](https://developer.android.com/tools/releases/platform-tools)) on the same network as the TV.

1. On the TV, open Settings > System > About and press OK 7 times on "Android TV OS build".
2. In System > Developer options, turn on **Wireless debugging**, then pair the PC with `adb pair`.
3. Download [`tools/install.ps1`](tools/install.ps1) and run:

   ```powershell
   powershell -ExecutionPolicy Bypass -File install.ps1 -Adb "C:\path\to\adb.exe" -Tv "TV_IP:PORT"
   ```

4. Open motekey on the TV. A short tutorial shows how to choose the app each button opens.
5. Turn debugging off again. motekey does not need it.

Why ADB? TCL stops newly installed apps from starting by themselves, so the service would be switched on but never run. The script allows auto-start for motekey only. To remove the app, run the same command with `-Uninstall`.

## Update

motekey checks for a new version when you open it. You can also select **Menu > Updates**. Android asks you to allow installs from motekey the first time.

## Privacy

- motekey uses Android's Accessibility service to notice the 6 buttons. It cannot read the screen and does not store key presses.
- It uses the Bluetooth permission only to show your remote's name and model. Neither leaves the TV.
- It goes online only to check for updates, when you open it or ask it to, and only to GitHub.

## Build

On Ubuntu 24.04, install the packages listed in [`build.sh`](build.sh) and run it. Pushing a tag such as `v0.0.1` builds, signs and publishes a release.

The screen is a web page in [`screen/`](screen), shown in a WebView. Its font is [Outfit](https://github.com/Outfitio/Outfit-Fonts), under the [SIL Open Font License](screen/Outfit-OFL.txt).

## Credits

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/dev-interactive.svg">
    <img src="assets/dev-interactive-light.svg" alt="dev / interactive" width="340">
  </picture>
</p>

<p align="center"><sub><i>motekey is an independent project, not affiliated with TCL, Google or any other brand mentioned here.</i></sub></p>
