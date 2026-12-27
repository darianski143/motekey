<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/motekey-logo-dark.svg">
    <img src="assets/motekey-logo.svg" alt="motekey" width="420">
  </picture>
</p>

<p align="center"><b>Hotkeys for your TV remote</b><br>Tired of a button you never use? Make it open the app you want.</p>

<p align="center">
  <a href="https://github.com/razandtim/motekey/releases/latest"><b>Download</b></a> ·
  <a href="#install">Install</a> ·
  <a href="#works-with">Works with</a> ·
  <a href="#privacy">Privacy</a>
</p>

<p align="center"><img src="assets/screens/before-after.gif" alt="Before: the Media Player button opens Media Player. Then Kodi is chosen for it in motekey. After: the same button opens Kodi on the TV." width="800"></p>

Your TV remote has buttons for Netflix, Prime Video, YouTube and other apps. motekey changes what they open. Press Netflix, get Stremio. Press YouTube, get SmartTube. No root needed.

## What it does

- **Six buttons, your apps.** Choose any app installed on the TV for each app button, or leave the button as it was.
- **Works from any screen.** The buttons open your apps wherever you are on the TV.
- **Shows your own remote.** It lights up as you press, with the name it has in the TV's Bluetooth menu.
- **Easy to undo.** Choose "TV default" and the button does what it always did.
- **Easy to update.** motekey tells you when there is a new version, with its release notes.

| | |
|:---:|:---:|
| <img src="assets/screens/home-timmy.png" alt="The main screen: six dots, one for each app button, next to a drawing of the remote"><br>**Six dots, six buttons** | <img src="assets/screens/choose-app.png" alt="The list of installed apps for the Netflix button"><br>**Choose any app on your TV** |
| <img src="assets/screens/menu-timmy.png" alt="The menu: Updates, Show remote, Tutorial and About"><br>**A small menu** | <img src="assets/screens/update.png" alt="A new version with its release notes"><br>**Updates with release notes** |

<sub>Sample apps, and an example of an update. On your TV you see the apps you have.</sub>

### The first time you open it

A short tutorial lets you practice on the real screen. It is only practice, so your buttons stay as they are.

<p align="center"><img src="assets/screens/first-run-timmy.gif" alt="The first start: a short tutorial, then Welcome to motekey" width="800"></p>

## Works with

Tested on one TV so far: **TCL 50C6K** (Android 14) with the **RC833A** Bluetooth remote. Other TCL models may use the same button codes, but they are untested.

<details>
<summary>Button codes</summary>

| Button | Key code |
|---|---|
| Netflix | 4062 |
| Prime Video | 4099 |
| YouTube | 190 |
| Media Player | 4057 |
| TCL Channel | 4020 |
| Disney+ | 4141 |

</details>

## Install

> [!IMPORTANT]
> **Install with a computer**. Later updates are made to work inside motekey, on the TV.
>
> In some countries, Google Play Protect blocks motekey when you download it on the TV, with "App blocked to protect your device". This happens to apps downloaded outside Google Play that use Accessibility, and motekey needs Accessibility to notice the buttons. TCL also stops new apps from starting by themselves, and the C6K series does not show the setting that allows it.

### Install with a computer

This script installs motekey, allows it to start and turns it on. It also works if you already installed motekey on the TV. You need Windows and `adb` ([Platform-Tools](https://developer.android.com/tools/releases/platform-tools)), on the same network as the TV.

1. On the TV, open Settings > System > About and press OK 7 times on "Android TV OS build".
2. In System > Developer options, turn on **Wireless debugging**, then pair the computer with `adb pair`.
3. Download [`tools/install.ps1`](tools/install.ps1) and run it. It downloads the latest motekey for you.

   ```powershell
   powershell -ExecutionPolicy Bypass -File install.ps1 -Adb "C:\path\to\adb.exe" -Tv "TV_IP:PORT"
   ```

4. Turn debugging off again. motekey does not need it.

### Install on the TV (does not work everywhere)

This is only for TVs that have the **Auto Launch** page (**Safety Guard > Permission Shield > Auto Launch**), in countries where Play Protect does not block it. On a TCL 55C6K in Romania it was blocked.

**1. Get motekey**

Install [Downloader by AFTVnews](https://www.aftvnews.com/downloader/) from Google Play on your TV, open it and enter this code:

<h3 align="center"><a href="https://aftv.news/6678255">6678255</a></h3>

It always downloads the latest version.

The TV asks you to allow installs from Downloader the first time. Allow it, then choose **Install**.

Or download `motekey.apk` from the [latest release](https://github.com/razandtim/motekey/releases/latest) on your phone or computer, and move it to the TV with a USB stick or an app such as Send Files to TV.

**2. Let it start by itself**

Open **Safety Guard > Permission Shield > Auto Launch** and turn on **motekey**. The names can differ a little between models. If you only see "Sensitive Permissions" there, install with a computer.

**3. Turn it on**

Open motekey and follow the tutorial. Then press OK on **motekey is off** and turn motekey on in the Accessibility settings. When it says **motekey is on**, choose your apps.

### Update

When a new version is out, the Menu button gets a yellow dot. Open **Menu > New update**. Android asks you to allow installs from motekey the first time.

### Remove

Uninstall it like any other app, in the TV's Settings > Apps. Your buttons go back to what they did before.

## If something does not work

| You see | What to do |
|---|---|
| **App blocked to protect your device**, from Play Protect | Do not turn Play Protect off. [Install with a computer](#install-with-a-computer) instead. |
| **motekey is off** | Press OK on it and turn motekey on in the Accessibility settings. If the TV does not let you, install with a computer. |
| **Not started yet** | The TV is stopping it from starting. Allow it under Auto Launch in Safety Guard, or [install with a computer](#install-with-a-computer). |
| **Not installed**, under a button | That app was removed from the TV. Choose another one, or install it again. |

## Privacy

- motekey uses Android's Accessibility service to notice the six buttons. It cannot read the screen and does not store key presses.
- It uses the Bluetooth permission only to show your remote's name and model. Neither leaves the TV.
- It goes online only to check for updates, when you open it or ask it to, and only to GitHub.

## Build

On Ubuntu 24.04, install the packages listed in [`build.sh`](build.sh) and run it. Pushing a tag such as `v1.0` builds, signs and publishes a release.

The screen is a web page in [`screen/`](screen), shown in a WebView. Its font is [Outfit](https://github.com/Outfitio/Outfit-Fonts), under the [SIL Open Font License](screen/Outfit-OFL.txt).

## License

Copyright (C) 2026 Razvan Andrei Timofte

motekey is free software under the [GNU General Public License v3.0](LICENSE). You may use, change and share it. If you share a changed version, share its code under the same license. It comes with no warranty.

The Outfit font has its own license, the [SIL Open Font License](screen/Outfit-OFL.txt).

## Credits

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/dev-interactive.svg">
    <img src="assets/dev-interactive-light.svg" alt="dev / interactive" width="340">
  </picture>
</p>

<p align="center">Developed by <a href="https://github.com/razandtim">Razvan Andrei Timofte</a></p>

<p align="center"><sub><i>motekey is an independent project, not affiliated with TCL, Google or any other brand mentioned here. App names and icons belong to their owners.</i></sub></p>
