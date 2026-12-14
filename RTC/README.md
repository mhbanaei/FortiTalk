# RTC — Ready To Commit

This folder is the staging area for what is ready to commit.
It holds build output only. It does not hold source code, keys, or config.

## Layout

- `Release/` — finished, signed Android builds, ready to publish or commit.

## File name rule (every update)

The APK file name must match the app version inside the APK:

```
FortiTalk-<versionName>.apk
```

Example for this build: `FortiTalk-1.10.2.apk`
(the app inside reports `versionName='1.10.2'`, `versionCode='14'`).

Every time a new version is built:

1. Build and sign the APK.
2. Read `versionName` from the APK (`aapt2 dump badging`).
3. Save the file in this folder as `FortiTalk-<versionName>.apk`.
   Do not use date or time in the name. Do not keep two files for one version.
4. Remove the old version file from this folder if it is replaced.
5. Write the new file name and its SHA-256 hash in the table below.

## Update rule — keep the install working

A new APK installs over the old one only if all three stay the same. Keep them fixed:

| Item | Fixed value — never change |
| --- | --- |
| Package name | `ts.fortitalk.app` |
| Signing key file | `fortitalk-release.keystore` (in the project root, never commit it) |
| Certificate SHA-256 | `6cf3827e8e0001d590cc1623120af2d24a3a623b4467617a39e50170edcb6d00` |

- Never make a new keystore. Never change the alias (`fortitalk`).
- Never change the package name.
- Only `versionCode` and `versionName` go up. `versionCode` must always be higher
  than the version on the phone, or Android refuses the update.
- Keep a safe backup copy of `fortitalk-release.keystore` outside GitHub.
  If the key is lost, no future APK can update an installed FortiTalk.

## Current release

| File | Version | SHA-256 |
| --- | --- | --- |
| `FortiTalk-1.10.2.apk` | 1.10.2 (14) | `e9ed95d5f9c3ba5cb1932242484f108a4a0c1a33a94de76ea1e087a7664f3679` |

Universal APK: one file, no splits. It carries native code for `arm64-v8a` and
`armeabi-v7a` (every Android phone), `minSdk 29`, targetSdk 36. It updates inside
itself over the old install because the package and the signing key never change
(see the update rule above — this was also tested on the phone: installing the
same APK again with `adb install -r` updated the same one app, not a second copy).

Default server: `v42.ir` is built in. It is the first item in the Community tab
(name "FortiTalk") and a default favourite with auto-connect, so a fresh
install connects to it on first open. If a user deletes that favourite, it
comes back next time the app loads favourites.

## What must not go here

- `fortitalk-release.keystore`, `keystore.properties`
- any `.kt`, `.java`, `.xml`, or Gradle build file
- `local.properties`

Those stay in the project root, outside this folder.
