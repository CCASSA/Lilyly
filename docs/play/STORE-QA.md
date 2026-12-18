# Release decision record

The build checks are technical evidence only. Review the final bundle on a Play testing track before making it public.

| Gate | What to verify | Evidence still required |
|---|---|---|
| Existing install | Upgrade a test install signed by the Play app signing key. Open a saved notebook, cycle log, medication schedule and imported book after updating. | Play-delivered installation on physical hardware; a debug keystore cannot substitute. |
| Privacy | Lock while a journal page is open, return from Recents, rotate and send a share intent while locked. Test both biometric authentication and Android’s device screen lock. | Real Samsung device, including notification denied and lock enabled. |
| Accessibility | TalkBack can name the Cycle calendar dates, scrapbook tools and Reading Nook navigation. At maximum supported text size the user can reach Save with the keyboard open. | Physical-device review and fixes for any blockers. |
| Recovery | Create a synthetic journal with media and a book, export an encrypted backup, and verify wrong-password rejection and successful restoration to a separate installation. Check the Android backup exclusions in the packaged app. | Confirm on the intended physical hardware that a device migration does not silently recreate private Lilyly records. Keep the original install until manual restore media and record counts have been checked. |
| Content | Audit listing claims, privacy disclosures, licenses, dependencies and packed release assets. Do not advertise planned features as implemented. | Public publisher contact, rights review and matching live privacy policy. |
| Store review | Check the uploaded AAB’s app signing certificate, release version code, device coverage, native-library compatibility, content rating and Play pre-launch report. | Publisher’s authenticated Play Console. |

## 0.80 handoff baseline

- **Available for preview testing:** [0.80 milestone](https://github.com/CCASSA/Lilyly/actions/runs/48799574491) at app revision `080f5bb817a94b11a7f28c4f53d44c0ca70636b9`. Seventy-five Android emulator tests and the synthetic legacy upgrade/merge checks passed. The preview package is not the production package and cannot upgrade it.
- **Compiled backup-policy evidence:** [0.80 production bundle emulator check](https://github.com/CCASSA/Lilyly/actions/runs/48803182631), source `7fb1c637d0a8bfd7733dc80c3fee5410c1252c27` (same Android source tree as the 0.80 preview). The test-key production splits installed; the installed base APK had no internet permission, and all nine storage domains were excluded in its legacy, cloud and device-transfer rules. This is not a Play install or physical Android data-transfer test.
- **First owner-controlled check:** If there is a spare Android phone or test-only profile, use [the physical test protocol](DEVICE-TEST-PROTOCOL.md) with a synthetic Cycle day and separate pregnancy notebook note. Confirm an in-place preview update retains both, then test large text/TalkBack and the single-day removal. Keep the original installation and any personal data untouched. If no spare environment is available, leave these checks unverified.
- **Before submitting a store test build:** The publisher must confirm the Play package/track, registered upload key, public contact and live privacy policy. Keep keys, passwords and personal health records out of chat and repository. Track submission, live review and independent clinical/localization review separately. See [publishing steps](PUBLISH.md).

## Android version coverage

The older [0.81 production emulator matrix](https://github.com/CCASSA/Lilyly/actions/runs/48808932043) passed at API 26 (minimum supported) and API 36 (target), at source `224cfdd6a6a390637b623102b7e00c88b61703b0`. Both x86_64 jobs confirmed the actual emulator API, installed the test-key production splits, launched the app, and verified the offline manifest and compiled backup exclusions. The regular [0.81 preview milestone](https://github.com/CCASSA/Lilyly/actions/runs/48806025341) separately passed 76 Android journeys on API 35. This matrix does not replace full journeys on both platform versions, an ARM device test, Android transfer between real phones, or a Play-delivered install. Follow the [Android SDK compatibility guidance](https://developer.android.com/guide/topics/manifest/uses-sdk-element) if the platform bounds change.

## Current Google Play release candidate

The [production preflight](https://github.com/CCASSA/Lilyly/actions/runs/50062075576) passed both API 26 and API 36 at source `a2804fd9cc0200cfd885bd52afe5c91558f970d0`, which includes the revised Settings privacy notice. Use the unsigned `app-release.aab` and its own `verified-bundle.sha256` from the [API 36 artifact](https://github.com/CCASSA/Lilyly/actions/runs/50062075576/artifacts/17121985171); do not substitute the older bundle with the same 0.81 label. Test keys are not upload keys. The separate 76-test preview is not this release bundle. Final policy, signing and Play-delivered testing remain open; see the [closed-test packet](CLOSED-TEST-PACKET.md).

## Samsung check with synthetic data

Use the [physical-device test protocol](DEVICE-TEST-PROTOCOL.md) to record pass/fail evidence without using personal records. No physical-device pass is recorded.

1. Update the matching preview in place; do not uninstall an existing installation. If the previews install separately, export an encrypted backup in the old app and use **Restore from backup → Merge backup** in the new one. Verify a made-up notebook entry and its media before trusting a merge.
2. On a made-up scrapbook page, position and rotate a nonprivate photo. Export a canvas PNG, reopen it in Files or Gallery and compare its composition. The PNG is not protected by Lilyly’s lock; delete the synthetic export after the check if you do not want it.
3. At large system text size, search and check a symptom, return to the daily log and verify its Save action remains reachable. Use TalkBack to confirm the checkbox state and calendar date are announced.
4. With notifications denied, check that manual records still work. If testing a generic reminder, use a made-up entry and remove it afterward. Do not rely on this preview for a time-critical reminder.
5. If a spare device is available, test Android device transfer using only synthetic records and a test account on both devices. Lilyly excludes its local storage from Android-managed backups and device transfer; its password-protected export is a separate, manually started path. An unencrypted PDF/PNG or an archive saved to an outside provider is outside Lilyly's control. Do not erase the old installation to run this check.

## Full product scope that remains

The release preflight does not retire the larger roadmap. Remaining areas include expanded pregnancy/TTC accessibility, independent clinical and localization review, schedule changes beyond weekdays and fixed-day intervals, deeper medication correlations, broader reference content and accessibility polish. See [Completion gates](../COMPLETION-GATES.md) for the complete working list.

Android platform reference: [Back up user data with Auto Backup](https://developer.android.com/identity/data/autobackup), including separate cloud and device-transfer rules. The production emulator workflow decodes the installed base APK’s legacy and modern rule XML and rejects any missing full-storage exclusions. Packaging checks do not replace hardware verification. See [Android APK Analyzer](https://developer.android.com/tools/apkanalyzer) for the resource decoder.
