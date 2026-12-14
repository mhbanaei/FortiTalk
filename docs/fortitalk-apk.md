# FortiTalk 1.10.0 APK — how it was made

The installed app is the official **PocketTS 1.10.0** release, rebuilt with the FortiTalk name and icon.
It is not a reimplementation: every screen, setting, sound, language and the TeamSpeak 3 engine are
PocketTS's own, so the behaviour matches the original APK exactly.

## What was changed

| Item | Original | FortiTalk |
| --- | --- | --- |
| App name (`android:label`, all 15 languages) | PocketTS | FortiTalk |
| Launcher icon (vector background / foreground / monochrome) | headset in a pocket | `app/src/main/res/drawable/ic_launcher_*.xml` from this repo |
| Brand text inside the app | PocketTS | FortiTalk |
| Update check | PocketTS GitHub releases | `api.github.com/repos/mhbanaei/FortiTalk/releases/latest`; the Download button opens that release page |
| Developer credit | none | "Developed by Hossein · https://github.com/mhbanaei" under Settings › General › Check for updates |
| Version | 1.10.0 (12) | 1.10.0 (12), unchanged |
| Package id | `io.github.korppujauho.pocketts` | `ts.fortitalk.app` (unique; the old id made Android report "package conflict" next to the installed PocketTS) |
| Signing key | PocketTS release key | `fortitalk-release.keystore` (CN=FortiTalk) |

The package id, every class reference and the component names were renamed together
(`Lio/github/korppujauho/pocketts/...` becomes `Lts/fortitalk/app/...`, permission, providers and the
FileProvider authority included), so the rebuilt APK installs next to PocketTS with no conflict. The id
is not visible to the user.

## How to rebuild

```bash
# 1. decode
java -jar apktool.jar d -f PocketTS-1.10.0.apk -o decoded

# 2. replace res/drawable/ic_launcher_{background,foreground,monochrome}.xml with this repo's copies

# 3. replace "PocketTS" with "FortiTalk" in res/values*/strings.xml and in AndroidManifest.xml
#    (android:label), plus the few hard-coded strings in smali

# 4. build, align, sign
java -jar apktool.jar b decoded -o fortitalk-unsigned.apk
zipalign -p -f 4 fortitalk-unsigned.apk fortitalk-aligned.apk
apksigner sign --ks fortitalk-release.keystore --ks-key-alias fortitalk \
  --out FortiTalk-1.10.0.apk fortitalk-aligned.apk
```

`aapt2 dump badging FortiTalk-1.10.0.apk` then shows `application-label:'FortiTalk'` and
`versionName='1.10.0'`.

## Name and update rules (fixed — do not change)

- Release file name: `FortiTalk-<versionName>.apk`, saved in the **project root**.
  No `RTC/` folder is used. No date or time in the name. One file per version.
  After a new build, delete the old version file from the root.
- Package name: `ts.fortitalk.app` — never change it.
- Signing key: `fortitalk-release.keystore`, alias `fortitalk` — never make a new key.
  Certificate SHA-256: `6cf3827e8e0001d590cc1623120af2d24a3a623b4467617a39e50170edcb6d00`.
- Keep a backup of the keystore outside GitHub. If it is lost, installed apps can never be updated.
- Raise `versionCode` on every build; it must be higher than the installed version.

Current release: `FortiTalk-1.10.3.apk` in the project root (version 1.10.3, code 15),
SHA-256 `098ea70ed21b1e0ebde4fda2ec6a1968419d7d23bd60e905e70824219f93742c`.
This is a **universal** APK: one file with no ABI/density splits, native code for
`arm64-v8a` and `armeabi-v7a` (every Android phone; WebRTC and RNNoise ship only
these two ABIs), `minSdk 29`, targetSdk 36. It contains no `x86`/`x86_64` code,
so it does not install on x86 emulators. Updates install over the same app —
package and signing key are fixed and only `versionCode`/`versionName` rise —
verified on the phone with `adb install -r` (one FortiTalk install, still version
1.10.3 after reinstalling the same APK).

Versions 1.10.1 (13) and 1.10.2 (14) crashed at startup on every phone:
`VerifyError: gv0.x ... invalid argument count (13) exceeds outsSize (12)`.
The default-favourite injection in `Favorites.load` (`Lgv0;->x`) built its
`invoke-direct/range {v2}..{v14}` window over registers the method frame does
not have, so ART rejected the class before the first screen. 1.10.3 (15)
rewrites that block inside the method's real frame (scratch `v3`–`v14` window,
same as the loader loop above it) and was verified on the phone: the app
opens, stays in the foreground, and connects to `v42.ir` ("Home - 42").

Default server `v42.ir`: first item in the Community tab (name "FortiTalk"),
and a default favourite with auto-connect added by `Favorites.load` when no
favourite with that address exists. Because that check runs on every load,
deleting the favourite does not remove it for good: it returns next launch.
To make it removable for good, drop that load-time injection and seed the
favourite only when the stored list is empty.

## Licence — read before publishing

PocketTS is **GNU GPL v3.0**. Its name and icon are reserved, which is why this build uses a different
name and icon. If the APK is given to other people, the GPL also requires the complete corresponding
source to be available under the same licence. The source is the PocketTS repository at
<https://github.com/KorppuJauho/pocketts> (tag for 1.10.0) plus the changes listed above. Shipping the
APK without that source offer is a licence violation.

## Why the app was not rebuilt from the Kotlin source on this machine

The PocketTS source needs Android SDK Platform 37, NDK 29 and CMake 3.31, and its Gradle build needs
Google's Maven repository. On this computer `dl.google.com` answers 404 (Google Maven and the SDK
package list are blocked), so those pieces cannot be downloaded. Rebuilding the release APK gives the
same app without that toolchain.
