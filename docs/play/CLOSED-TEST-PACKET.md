# Lilyly 0.81 Google Play closed-test packet

## Build to stage

- Production package: `com.lilyly.app`, version name `0.81.0`, version code `81`, min SDK 26, target SDK 36.
- [Validated candidate and manifest artifacts](https://github.com/CCASSA/Lilyly/actions/runs/48808932043). Download one of the two production preflight artifacts and use its `verified-bundle.sha256` to check the extracted unsigned `app-release.aab`. This artifact is the verified 0.81 baseline, not the updated release-branch bundle: the release branch now expands the in-app Settings privacy notice. Build and rerun the production preflight on the exact release candidate before upload. Do not upload the baseline as though it contains the amendment. Preview packages use separate application IDs; Play cannot update the preview in place.
- No signing keys in the repository. Owner-controlled upload signing only; verify against the upload certificate registered in Play Console. If version code 81 is already used in Play Console, take the next free code and rebuild/verify rather than editing the bundle. The emulator test keys are not upload keys.
- Evidence: 76 preview emulator journeys passed; app bundle delivery and backup exclusions passed minimum and target SDK emulator checks. No result for an ARM phone, physical upgrade or Play delivery yet.

## Copy to stage for review

**Title**: Lilyly

**Short description**: A private cycle tracker, journal and grimoire for the rhythms of your days.

**Full description**:

Open Lilyly to the moon, your cycle and a place to check in. Your daily page is a starting point for noticing patterns, making a journal page or keeping a small ritual. See what you’ve recorded on a day, from sleep and mood to cycle observations.

In the Cycle Garden, find everyday or less common symptoms, add wording that fits you, and revisit the days you logged them. Keep separate dated notes in the Pregnancy notebook. If you want to share a record of one symptom, export an unencrypted text copy of its selected dates and optional intensity, without notes or other symptoms.

Make a scrapbook with photos and words, save a passage from a book you brought into the Reading Nook, or arrange a tarot spread of your own. Use Sanctuary for check-ins and medication notes. Lilyly has no account; entries stay on your device, with optional app lock and password-encrypted backup. Copies you save or share outside the app are managed separately.

Lilyly is not a medical device and does not diagnose, treat, cure or prevent any medical condition. Its cycle estimates are not a method of contraception. Seek advice from a healthcare professional for diagnosis or treatment.

**Testing release notes**: This test build includes the expanded Cycle symptom library and lets you save a text copy of one symptom’s dates and optional intensity without including other entries. Test with made-up data and keep your existing preview installed.

## Phone screenshots to capture

These are a shot list, not finished graphics. Capture the actual 0.81 phone UI on a clean emulator or test phone, using invented records only. Use portrait 1080 × 1920, no personal content, and verify rights for all visible assets. Do not imitate another app’s visuals or imply clinical approval. See [Google Play preview asset specs](https://support.google.com/googleplay/android-developer/answer/9866151).

| Order | Visible screen and synthetic fixture | Suggested alt text |
| --- | --- | --- |
| 1 | Home: moon and actual daily shortcuts | Lilyly Home with moon phase and daily shortcuts |
| 2 | Cycle: calendar and synthetic daily observations | Cycle calendar with sample symptom entries |
| 3 | One symptom’s history with Export these dates visible; no file destinations | One symptom’s recorded dates and export action |
| 4 | Scrapbook with an original rights-cleared botanical image, or Reading Nook with an original cover and text | Lilyly scrapbook with a botanical journal page (adjust if showing Reading Nook) |

Keep the original Lilyly motif for the 512 × 512 store icon and 1024 × 500 feature graphic. Verify the actual image dimensions and rights before staging. A listing-only change does not require rebuilding the app.

## Play Console sequence

1. Confirm account owner access, whether the account can create a closed test, any owner identity/device verification, the app package, and the registered upload certificate. Use the owner's verified publisher identity and approved public support contact. Do not use a private address as an unapproved public contact.
2. Stage screenshots with synthetic data, approved icon/feature art, and a public privacy-policy URL matching the in-app policy and publisher. Confirm asset distribution rights. Complete the [health declaration](https://support.google.com/googleplay/android-developer/answer/14738291) for actual reproductive health, mental health, sleep and medication features. Review Data safety, content rating, audience, ads and app access against the signed build. Use [PUBLISH.md](PUBLISH.md) for the disclosure worksheet; test that the privacy policy loads without authentication. The [hostable privacy draft](privacy-draft.html) now documents the 0.81 symptom export; its disclosure matches the warning in the export dialog and the amended Settings notice on this branch. Before uploading, replace the public contact placeholders and confirm the final policy text or link is available from Settings, not just in a feature dialog. Verify permissions and declarations on the exact staged bundle.
3. Stage the signed AAB for internal or closed testing. Internal testing is optional; it does not start the mandatory closed-test clock. If the [new personal account rule](https://support.google.com/googleplay/android-developer/answer/14151465) applies, run a closed test with at least 12 continuously opted-in testers for 14 days and collect genuine feedback before applying for production. No test accounts or results should be invented.
4. Keep the existing preview and private records intact. On one ARM phone, install a Play test build, make synthetic entries, then verify the next Play build upgrades them without data loss. Run the [device protocol](DEVICE-TEST-PROTOCOL.md) and check the Play pre-launch report. Compare any preview migration only via encrypted backup/restore; never uninstall the preview before checking the transfer.
5. Fix any blockers, then apply for production. Record actual evidence from Play Console, not estimates or a promised review date.

## Tester handoff checklist

- Confirm the tester has opted in with the Google account permitted on the testing track and installed the Play build.
- Log two synthetic Cycle symptoms and a separate journal note. Check that a text copy includes only the chosen symptom and dates. Keep private information out of any screenshot or feedback.
- Try the app lock, large text, and notification permission on the physical device. Save and restore a synthetic encrypted backup in a separate test install using the device protocol.
- Record phone model, Android version, installed build, feature tested, steps, expected and actual behavior. Ask before sharing logs or screenshots outside the test group.
