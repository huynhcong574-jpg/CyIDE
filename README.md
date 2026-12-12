# CyIDE

Android IDE for **LÖVE 2D (Lua)** with a built-in **file manager**, in a purple / dark-cyan / blue
low-poly UI.

CyIDE is a merge of two reverse-engineered (decompiled) projects, republished with the permission of the
original author (granted on Discord; the author plans to open-source the original later):

| Part | Origin | Where |
|---|---|---|
| LÖVE editor, runner, templates, APK exporter | "love2d-engine" decompile | `dev.cyide.*`, `org.love2d.*`, `org.libsdl.*` |
| File manager (tabs, archives, analyzer, viewers, FTP/SFTP, web share) | RS File Manager 2.3.2 reconstruction | `dev.cyide.files.*` |

## Package renames

* applicationId / namespace: `dev.cyide.app`
* `com.rk.*` → `dev.cyide.*`
* `com.edili.*`, `com.jecelyin.*`, `com.github.player` → `dev.cyide.files.*`
* **Not renamed on purpose** (native code looks them up by their original name):
  `com.rk.love2d.api.EngineAPI` (`engineapi.so`), `org.libsdl.app.*` (`libSDL3.so`),
  `org.love2d.android.GameActivity`, `com.termux.terminal.*`. The broadcast action strings
  `com.rk.love.ACTION_*` also stay, because the bundled `love-export/classes.dex` uses them.
* RS File Manager's unused native libraries and web assets (ads/office/ace editor) were not carried over.

## How the two halves connect

* Drawer → **Files** (or the empty-state button) opens the file manager.
* In the file manager, tapping a `.lua` file opens it in the CyIDE editor, tapping a `.love` file runs it.
* One `Application` (`dev.cyide.App`), one `FileProvider` (`${applicationId}.fileprovider`).
* The file manager's *Theme* screen (Light / Dark / Black / System) also drives the Compose IDE. Default: dark.

## Build

CI: push to GitHub → **Actions → Build CyIDE APK** → download the `CyIDE-apk` artifact
(`debug` and `release`). Push a tag like `v1.0.0` to also publish a GitHub Release.

Optional release signing: add repo secrets `CYIDE_KEYSTORE_BASE64`, `CYIDE_KEYSTORE_PASSWORD`,
`CYIDE_KEY_ALIAS`, `CYIDE_KEY_PASSWORD`. Without them the release APK is signed with the debug key.

Local: `./gradlew assembleDebug` (JDK 17, Android SDK 36).

## Branding assets

`python3 tools/gen_assets.py avatar.jpg` regenerates the launcher icons, in-app avatar and the low-poly
vector backgrounds (needs Pillow).

## Known limitations

* `LoveApkExporter` bundles dex + native libs + `game.love` but no `AndroidManifest.xml` / resources, so
  "Export APK" does not yet produce an installable APK (inherited from the decompile). "Export .love" works.
* The reverse-engineered sources were never compiled together before; expect to fix small things after the
  first CI run.
