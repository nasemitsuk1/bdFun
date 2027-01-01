---
name: bdfun-upstream-merge
description: >-
  End-to-end workflow for merging upstream `QxTeak/bdFun` (`upstream/main`)
  into the `custom` branch while enforcing `docs/CUSTOM_MERGE_GUARDRAILS.md`:
  fetch and merge, resolve conflicts, rebase `tools/patches/` against updated
  AdaptiveTeakUI snapshots, verify `assembleRelease` and targeted tests,
  update `docs/CUSTOM_MERGE_GUARDRAILS.md`, commit locally, install the APK
  via `adb install -r` with a concise summary of upstream improvements, wait
  for user device verification, and only then run `git push origin custom`.
  Use when the user asks to merge/sync upstream main into `custom`, re-merge
  after a new upstream release, or push a verified merge.
---

# bdFun Upstream Merge Workflow (`custom`)

This skill defines the standard merge-verify-install-confirm-push cycle for the `custom` branch of `nasemitsuk1/bdFun`.

## Hard Gate

- **Never push to `origin/custom` automatically.** Always stop after installing the APK and summarizing changes, then wait for explicit user confirmation that the device test looks good before running `git push origin custom`.
- Always read `docs/CUSTOM_MERGE_GUARDRAILS.md` before resolving any conflict; it is the single source of truth for red-line rules and per-file ownership.

## Step 1: Pre-check and Fetch Upstream

1. Check branch and working tree state:
   ```powershell
   git status -sb
   git remote -v
   ```
   - Ensure the current branch is `custom`.
   - If a previous merge is still in progress and the user asked to re-merge, run `git merge --abort` first.
   - If there are unexpected unstaged changes unrelated to a merge, stop and ask before discarding anything.
2. Fetch upstream and inspect incoming commits/tags:
   ```powershell
   git fetch upstream --tags
   git log --oneline HEAD..upstream/main
   ```
   Record the latest upstream tag (if any), HEAD commit hash, and commit count for the commit message, guardrails doc, and summary.

## Step 2: Merge and Resolve Conflicts

1. Run the merge without opening an editor:
   ```powershell
   git merge upstream/main --no-edit
   ```
2. List all conflicted files and conflict types (`UU`, `AA`, `DU`, `UD`, etc.):
   ```powershell
   git status --short | Where-Object { $_ -match '^(UU|AA|DU|UD|AU|UA|DD) ' }
   ```
3. Read `docs/CUSTOM_MERGE_GUARDRAILS.md` and resolve each conflict using both diffs (`git diff <merge-base>..HEAD -- <file>` and `git diff <merge-base>..upstream/main -- <file>`):
   - Preserve all `custom` red lines (no remote JSON settings cloud control, `refreshRemoteSettings() = Unit`, disabled startup update check, no splash animation, custom font wrapper, vendor/native transitions instead of `XiaomiTransition`/`OneTakeActivity`/`OneTakeLayers`, custom icons/about/tabs/dock).
   - Keep pure helper files when newly required by non-conflicting upstream code (for example, `OneTakeCapture.kt` for `ActivitySlide.kt`).
   - Fuse upstream functional improvements into kept `custom` files where compatible (for example, `onRetry`, `formatRelativeTime`, `LocalFollowMenu`, `MaterialQualityKey` alongside `CustomPush`).
   - When `settings-index.json` changes, compute the exact setting entry count with Python and update `infra/storage/src/test/kotlin/com/aritxonly/bdfun/infra/storage/JsonSettingsIndexCodecTest.kt` to match.
4. Confirm zero conflict markers remain across all resolved files and stage them (`git add` / `git rm`).

## Step 3: Sync AdaptiveTeakUI & Miuix Snapshots and Patches

1. Check whether `gradle/adaptive-teakui/revision` or `gradle/adaptive-teakui/*.patch` changed in the merge.
2. Run both setup scripts:
   ```powershell
   python tools/setup-adaptive-teakui.py
   python tools/setup-miuix.py
   ```
3. If any local patch in `tools/patches/` fails to apply:
   - Inspect the target files inside `.local/AdaptiveTeakUI-<rev>` after upstream patches have been applied.
   - Re-apply the minimal `custom` delta on top of the updated files, preserving new upstream modifiers/features.
   - Regenerate the affected patch file(s) with LF line endings, reset `.local/AdaptiveTeakUI-<rev>`, and re-run `python tools/setup-adaptive-teakui.py` until it exits `0`.
   - Stage the updated `.patch` file(s).

## Step 4: Build Release APK and Run Targeted Tests

Use the Android Studio JBR (JDK 21):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleRelease
.\gradlew.bat :infra:storage:testDebugUnitTest --tests "com.aritxonly.bdfun.infra.storage.JsonSettingsIndexCodecTest"
```

- If compilation fails (for example, missing imports after upstream refactors or nullable callback type mismatches), fix the root cause cleanly and re-run until `BUILD SUCCESSFUL`.
- Confirm `app\build\outputs\apk\release\app-release.apk` exists and check its timestamp/size.

## Step 5: Update Guardrails and Commit Locally

1. Update `docs/CUSTOM_MERGE_GUARDRAILS.md`:
   - Update the sync baseline date, upstream tag, and commit hash.
   - Add or update any new conflict-file ownership notes, patch rebase revision notes, or `settings-index.json` count discovered during this merge.
2. Stage all resolved/fixed files, updated patches, and `docs/CUSTOM_MERGE_GUARDRAILS.md`, then commit:
   ```powershell
   git commit -m "Merge upstream/main (<tag-or-hash>) into custom"
   ```
3. **Do not push yet.**

## Step 6: Install via ADB and Report Summary

1. Check connected devices:
   ```powershell
   adb devices
   ```
   - If a device is connected, install:
     ```powershell
     adb -s <serial> install -r app\build\outputs\apk\release\app-release.apk
     ```
   - If no device is connected, finish the build/commit report and ask the user to plug in USB or enable wireless debugging before installing.
2. Present a concise, clear summary covering:
   - Merge commit hash, upstream tag/hash, and incoming commit count.
   - **What changed/improved upstream**: grouped user-visible features, bug fixes, performance/UI tweaks, and PR highlights derived from `git log` (skip noisy internals).
   - **Preserved `custom` customizations & notable conflict resolutions**.
   - **Build, test, and `adb install` status**, plus targeted items worth checking on-device (referencing the checklist in `docs/CUSTOM_MERGE_GUARDRAILS.md` and any newly merged areas).
3. Explicitly ask the user to verify on their phone and confirm whether to run `git push origin custom`.

## Step 7: Push After User Confirmation

- **Only after** the user confirms the build works fine on-device (and explicitly approves pushing):
  ```powershell
  git push origin custom
  ```
  Report the pushed range/commit hash.
- If the user reports any issue instead, fix it on top of the merge commit (or amend if requested), rebuild `assembleRelease`, re-install via `adb install -r`, and wait for confirmation again before pushing.
