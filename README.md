# android-tv-developer-enabler

A tiny Android APK that tries **9 different paths** to reach the hidden
Developer Options on Android-based TVs where the manufacturer has removed
the normal UI entry point.

**For your own devices.** This is a development convenience tool, not an
exploit. It does not grant any permission you didn't already have — it
only navigates to the standard `android.provider.Settings` activities that
exist on every Android device.

## Why this exists

On many Android-based TVs (Samsung Tizen with Waydroid layer, some Mi/TCL/
Hisense models, certain firmware revisions), the manufacturer ships AOSP
Settings but **hides the entry point** to Developer Options. The platform
APIs still exist; only the UI link is removed.

This APK presents 9 buttons. Each button fires one of the standard Android
intents or settings APIs that *should* open Developer Options. Different
manufacturers/ROMs hide different paths — try them in order until one works.

## Buttons

| # | Action | Notes |
|---|--------|-------|
| 1 | `Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS` | Standard intent (deprecated API 31+, still works on most) |
| 2 | Direct component `com.android.settings.DevelopmentSettings` | Old AOSP class name (pre-Android 8) |
| 3 | Direct component `com.android.settings.development.DevelopmentSettingsActivity` | New AOSP class name (Android 8+) |
| 4 | `SubSettings` + `DevelopmentSettingsDashboardFragment` | Generic AOSP fragment path |
| 5 | `Settings.ACTION_DEVICE_INFO_SETTINGS` | Opens "About device" — tap build number 7× manually |
| 6 | `Settings.Global.putInt(ADB_ENABLED, 1)` | Needs `WRITE_SECURE_SETTINGS` permission (usually denied) |
| 7 | Shell `settings put global adb_enabled 1` via `Runtime.exec` | Needs root or shell |
| 8 | `Settings.ACTION_SETTINGS` | Universal — opens system Settings root |
| 9 | `Settings.ACTION_WIRELESS_SETTINGS` | Some ROMs expose ADB toggle under Wireless |

Buttons 1–4 are direct attempts. If those fail, fall back to button 5
(connect-to-build-number manual method) or buttons 6/7 (require elevated
permission and are unlikely to work on a stock device).

## Compatibility

| Platform | Works? | Best button |
|----------|--------|-------------|
| Generic Android TV (Sony Bravia, Mi, TCL, Hisense, Xiaomi) | ✅ | Try 1, 3, 5 |
| Android phones / tablets | ✅ | Same |
| Samsung Tizen TVs with Waydroid Android layer | ✅ | 5 (tap build number 7×) |
| Fire TV (Amazon Android) | ⚠️ Partial — Amazon blocks some intents | 1, 5 |
| Pure Tizen TV (no Android) | ❌ | Can't run APKs at all |
| LG webOS | ❌ | Not Android |
| Apple TV / iOS | ❌ | Wrong OS |

## Install

Prebuilt APK at `apk/android-tv-developer-enabler.apk` (12 KB).

```bash
# Via ADB
adb install apk/android-tv-developer-enabler.apk

# Or push to TV's storage and install via on-screen file browser
adb push apk/android-tv-developer-enabler.apk /sdcard/Download/
```

After install, launch from the TV's app drawer (the APK declares both
`LAUNCHER` and `LEANBACK_LAUNCHER`, so it shows on phone and TV interfaces).

## Build from source

The project uses raw Android build tools (no Gradle). Set `ANDROID_HOME`,
then run `build.sh`:

```bash
export ANDROID_HOME=$HOME/Library/Android/sdk    # macOS default
./build.sh
# → produces dev-enabler.apk in current directory
```

Requirements:
- Android SDK (build-tools 30+ / 33+ / 34+ all work)
- `aapt` or `aapt2`, `d8` (or legacy `dx`), `zipalign`, `apksigner`
- JDK 11+

The build script will create a debug keystore on first run.

## License

MIT — see `LICENSE`. Use at your own risk on devices you own or have
authorization to modify.
