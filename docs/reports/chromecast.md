# Chromecast with Google TV: test report

Filled in from [chromecast-test.md](../chromecast-test.md). No addresses, serial numbers, codes or account names here.

- **Date:** 2026-12-30
- **motekey version:** 1.1 for the tests in step 5. 1.0.3 was already installed and on during step 4.

## The Chromecast (step 3)

- **Model:** Chromecast HD
- **Device** (sabrina or boreal): boreal
- **Android version:** 14
- **Build:** UTTC.250917.004

## The remote (step 4)

- **Name:** Chromecast Remote
- **Vendor and product:** vendor 0x18d1, product 0x9450
- **KeyLayoutFile:** /odm/usr/keylayout/Vendor_18d1_Product_9450.kl

| Button | MSC_SCAN | Key name |
|---|---|---|
| YouTube | 000c0077 | KEY_UNKNOWN |
| Netflix | 000c0078 | KEY_UNKNOWN |
| Back | 000c0224 | KEY_BACK |
| Home | 000c0223 | KEY_HOMEPAGE |
| Mute | 000c00e2 | KEY_MUTE |
| Volume up | 000c00e9 | KEY_VOLUMEUP |
| Volume down | 000c00ea | KEY_VOLUMEDOWN |
| Input | 000c0089 | KEY_TV |

**Who handles YouTube:** motekey was already installed and on during this step, with SmartTube chosen for YouTube. The start came from motekey's own uid, and there was no `GlobalKey` line:

```
ActivityTaskManager: START u0 {act=android.intent.action.MAIN cat=[android.intent.category.LEANBACK_LAUNCHER] flg=0x10200000 pkg=org.smarttube.stable cmp=org.smarttube.stable/com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity
```

**Who handles Netflix:** Google's `chromecastservice`, with motekey on:

```
GlobalKeyReceiver: launchNetflix: fromNonInteractive: false
ActivityTaskManager: START u0 {flg=0x10000000 cmp=com.google.android.chromecast.chromecastservice/.TurnScreenOnActivity
ActivityTaskManager: START u0 {act=com.netflix.action.NETFLIX_KEY_START flg=0x10020000 pkg=com.netflix.ninja cmp=com.netflix.ninja/.MainActivity
```

**Global keys, if the TV answered:**

```
KEYCODE_TV_INPUT=com.google.android.chromecast.chromecastservice/com.google.android.chromecast.chromecastservice.GlobalKeyReceiver,dispatchWhenNonInteractive=false
KEYCODE_BUTTON_3=com.google.android.apps.tv.launcherx/com.google.android.apps.tv.launcherx.remotecontrol.GlobalKeyListener_Receiver,dispatchWhenNonInteractive=true
KEYCODE_BUTTON_4=com.google.android.chromecast.chromecastservice/com.google.android.chromecast.chromecastservice.GlobalKeyReceiver,dispatchWhenNonInteractive=true
KEYCODE_PAIRING=com.google.android.chromecast.chromecastservice/com.google.android.chromecast.chromecastservice.GlobalKeyReceiver,dispatchWhenNonInteractive=true
KEYCODE_MACRO_1=com.google.android.apps.tv.launcherx/com.google.android.apps.tv.launcherx.remotecontrol.GlobalKeyListener_Receiver,dispatchWhenNonInteractive=true
```

## motekey (step 5)

- **How it was installed** (installer or adb), and any warning on the TV: adb, `install -r` over 1.0.3. The app choice and the Accessibility setting were kept. No warning was reported.
- **Was the Accessibility setting restricted:** no, it could be turned off and on again from the TV. This was an update of an app that was already allowed, so a first install was not tested.

| Test | yes, no or not tested | What happened |
|---|---|---|
| 1. motekey is on | yes | |
| 2. YouTube jumps to its button | yes | |
| 3. YouTube opens only the chosen app | yes | SmartTube was chosen. |
| 4. The same from inside another app | yes | From inside Netflix. |
| 5. Netflix still opens Netflix | yes | |
| 6. Volume, pressed and held | no | One press is one step. Holding does not repeat while motekey is on. With the motekey service turned off, holding is smooth. Turned on again, the problem came back. See the note below. |
| 7. The other buttons | yes | |
| 8. After a restart | yes | SmartTube opened, without opening motekey first. |

**Volume, on and off:** these are the volume steps Android logged (`dumpsys audio`) on the same remote, a few minutes apart.

- motekey on: 7 steps up in about 7 seconds, mostly 1 to 3 seconds apart, with no steady repeat.
- motekey off: 11 steps up in about 1 second, and 9 steps down in about 1 second, many of them about 50 ms apart.

## Netflix (step 6)

| Test | yes, no or not tested | What happened |
|---|---|---|
| 1. The white remote with two buttons | not tested | 1.2 was not released yet. |
| 2. Netflix jumps to its button | not tested | 1.2 was not released yet. |
| 3. Netflix opens only the chosen app | not tested | 1.2 was not released yet. |
| 4. After a restart | not tested | 1.2 was not released yet. |
| 5. Zoom, Circles and Pills | not tested | 1.2 was not released yet. |

**The motekey lines from the log:** not tested

## Anything else you noticed

- The volume problem in test 6 is the main finding. `KeyService` returns `false` for the volume keys, so motekey does not swallow them itself. Our guess, not tested: Android stops repeating a held key when an accessibility service filters key events.
- Mute, Volume up, Volume down and Input all reach the Chromecast as key events on this remote.
