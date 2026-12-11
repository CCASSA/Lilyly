# Lilyly physical Android test protocol

Status: **Not run on a physical device.** Use this sheet with a tester’s explicit agreement. An emulator pass or an APK download is not a handset pass.

## Prepare without touching personal records

- Use a spare Samsung or a test-only Android user/profile where possible, with local synthetic records only. Record the model (not serial/IMEI), Android and One UI versions, build version, and preview or Play track.
- Before installing a preview, verify the supplied APK digest and confirmed signer lineage against the build record. Test only an in-place update within the same preview signing lineage. If the package is different or Android rejects the update, stop; do not uninstall, clear data, reset the phone, or disable protection to make it install. A Play-track migration is a separate test with Play-delivered builds.
- Seed one clean, recognizable fixture per area: a journal page with a locally created colour swatch, a dated cycle entry and separate pregnancy note, a made-up medication record, and a public-domain or self-authored test book. Use invented text such as “Device test leaf”; no personal dates, images, health details, prescriptions or access credentials.
- Keep fixtures, screen captures, the encrypted backup and its password private. Reports should contain reproduction steps and actual/expected outcomes, not screenshots of a private journal or device settings.

## Run and mark Pass / Fail / Not tested

| Check | Action using test data | Pass condition |
| --- | --- | --- |
| Preview continuity | Install a newer verified preview over the matching test install. Reopen each fixture, including attachments, and record the app label/version. | The same installation opens and all fixtures are intact. |
| App lock and Recents | Under **More → Settings & privacy**, enable **App lock** on the test profile. Open the test journal; go Home, open Recents, return, cancel authentication, rotate while locked, then unlock. Test fingerprint and **Use screen lock** separately when enrolled. | Recents and screenshots reveal no fixture content; cancel keeps the app locked; successful Android authentication reopens it. Mark unenrolled methods “Not tested.” |
| Share while locked | With the app locked, share the synthetic swatch from a local test app to Lilyly. Cancel first; then repeat, authenticate and explicitly keep the card. | No content is shown or saved before unlock and explicit approval; the approved card appears once. No automatic upload or third-party account is required. |
| Large type and TalkBack | Increase system font and display sizes on the test profile. With TalkBack, open a Cycle date, check a symptom, hear the state, then save. From a past Pregnancy notebook note, log a symptom for that date and verify today's entry is unchanged. Check **Temperatures & tests**, journal editing, and the Reading Nook. | Controls remain reachable, announce meaningful labels and state, and Save can be reached with the keyboard open or after dismissing it. Record actual system settings and any control that clips or has no spoken label. |
| In-checklist care guidance | In a synthetic Pregnancy log at maximum text, search and scroll within the checklist until the warning label “Baby moving less than usual” is reachable. Bookmark it first, then select it separately. Compare an ordinary non-warning choice. | A pin alone and an ordinary choice do not open a warning. When the warning label is selected, the care dialog opens before Done without scrolling or switching tabs. Confirm TalkBack announces the dialog and reads the guidance in order; after closing it, check **View care guidance** opens it again. Nothing should save unless the day is explicitly saved. |
| Remove one saved Cycle day | With a synthetic daily log and separate pregnancy notebook note on the same test date, choose **Remove saved daily log**, cancel, then repeat and confirm. Reopen the date, pregnancy note and a different saved day. | Cancel preserves the log. Confirmation removes only the selected daily log. The separate pregnancy note and different date remain intact. |
| Notifications denied | Deny app notifications and save a test medication entry by hand. Then enable notifications and use **Send a test reminder**. On separate runs test a user-set date window under ordinary settings and under battery restrictions. | Manual logging works without permission; the notification contains no entered name or dose; starting/ending bounds are respected. Record delay and battery setting, not a guarantee of time-critical delivery. |
| Encrypted recovery | Use **Create encrypted backup**. Restore to a separate clean test install. Try an incorrect valid-length password, then the correct one; review before **Merge backup**. Test again with a locally changed duplicate plus a new unique fixture. | Wrong password changes nothing; correct merge restores unique entries and attachments, preserves local duplicates, and does not replace the recipient's app-lock settings. The source install remains available. |
| Android transfer | Only with two spare devices or test-only profiles and test accounts, run the supported device-transfer flow without choosing Lilyly’s manual backup file. Do not reset a personal phone. | The new device does not silently recover Lilyly’s private records via Android transfer. Record the transfer tool and tested device pair. Leave “Not tested” if unavailable. |
| Visual export | With the synthetic scrapbook page open, export one PNG and one visual PDF; open both in a local viewer. | Page composition matches the saved canvas. Shared outputs are not encrypted by Lilyly; use synthetic exports and clean up only your test files. |

If an authentication failure exposes data, a backup loses or overwrites records, or an upgrade appears to require uninstalling, stop that path and do not promote the build. Note the last successful checkpoint and preserve the original install. Do not take screenshots to prove a leak if they would reveal private data.

## Record evidence

```text
Build / SHA:
Install type: preview in-place / Play testing track
Device model / Android / One UI:
System font and display size:
Test row / result: Pass, Fail, or Not tested
Steps:
Expected:
Actual:
Synthetic data only confirmed: yes / no
```

A pass applies only to the build and hardware recorded above. [Release decision record](STORE-QA.md) tracks the separate publisher, production signing, clinical-content and Play gates.
