# Task 2 Report — Manifest: LauncherAliasDefault as cold-install default icon

**Status:** DONE

## What I changed

`app/src/main/AndroidManifest.xml` (`<application>` block):

1. **Added `LauncherAliasDefault`** between `</activity>` (MainActivity) and `LauncherAliasHappy`:
   - `android:name=".LauncherAliasDefault"`, `android:enabled="true"`, `android:exported="true"`
   - `android:icon="@mipmap/ic_launcher"`, `android:roundIcon="@mipmap/ic_launcher_round"` (star icon)
   - `android:label="@string/app_name"`, `android:targetActivity=".MainActivity"`
   - MAIN + LAUNCHER intent-filter (exact XML from the brief, verbatim).
2. **Set `LauncherAliasHappy` → `enabled="false"`** (was `true`).
3. **Verified `LauncherAliasNorm` and `LauncherAliasSad` are already `enabled="false"`** — no change needed.

## Verify command + output

```
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat :app:assembleDebug --console=plain

> Task :app:assembleDebug
BUILD SUCCESSFUL in 33s
41 actionable tasks: 8 executed, 33 up-to-date
```

Build shows only pre-existing warnings (`tools:node="remove"` for READ_MEDIA_* permissions) — unrelated to this change. Manifest merge succeeded; `@mipmap/ic_launcher_round` resolves.

## Files changed

- `app/src/main/AndroidManifest.xml` — +15 / -1 (1 file, committed)

## Commit

- `dc3f667` — `feat: manifest LauncherAliasDefault as cold-install default icon`
- Staged only `AndroidManifest.xml`; pre-existing modifications (`.idea/deploymentTargetSelector.xml`, `.superpowers/sdd/*`) left untouched.

## Self-review findings

- Phase 1 (root cause): controller `LauncherIconController.apply` iterates `LauncherIconState.entries` and calls `setComponentEnabledSetting` on every entry. `LauncherIconState.DEFAULT("LauncherAliasDefault")` exists (added in earlier task, confirmed in `LauncherIconState.kt:4`), so the manifest now declares a component the controller previously would have targeted without a declaration → would throw `IllegalArgumentException` (NameNotFoundException). Now resolved; manifest merge confirms the component is declared.
- Phase 2 (minimal fix): only declarative manifest changes, exactly per brief. No code, resource, or string changes.
- Phase 3 (self-check):
  - All 4 aliases present, exactly one (`LauncherAliasDefault`) enabled → cold install shows star icon.
  - MainActivity has no MAIN/LAUNCHER intent-filter → no duplicate launcher entry.
  - XML well-formed, prettier-consistent, matches existing alias block style; `processDebugMainManifest` passed.
  - Edits verified by re-reading the full manifest after edit.
- Phase 4: history doc not updated — plan commits are strict-scoped (prior feat `11e4536` also didn't touch `docs/history.md`); logging owned by orchestrator.

## Concerns

- **Runtime icon switching not exercised** — verify on device that `setComponentEnabledSetting` on `LauncherAliasDefault` + disabled Happy/Norm/Sad yields the star icon on cold install and correct swap on transaction change. Manifest-level correctness is confirmed by build only.
- **Upgrade behavior**: existing installs from a build where Happy was the default will keep the current launcher icon until `apply` runs again (e.g., at next `ON_STOP` with a summary) — no data loss, but icon may not instantly change on upgrade. This is expected per the design.

## How to verify

1. Fresh install of `assembleDebug` APK → launcher shows star icon (default).
2. Add/delete a transaction → icon switches to happy/norm/sad per summary; no crash in `LauncherIconController.apply`.