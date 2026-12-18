# Lilyly 0.81 Google Play closed-test packet

## Build to stage

- Production package: `com.lilyly.app`, version name `0.81.0`, version code `81`, min SDK 26, target SDK 36.
- **Unsigned candidate with the updated Settings privacy notice:** [production preflight](https://github.com/CCASSA/Lilyly/actions/runs/50062075576) at source `a2804fd9cc0200cfd885bd52afe5c91558f970d0`. Download the [API 36 artifact](https://github.com/CCASSA/Lilyly/actions/runs/50062075576/artifacts/17121985171), extract it, and compare `app-release.aab` with that artifact’s `verified-bundle.sha256` (run `sha256sum -c verified-bundle.sha256` from the extracted directory, keeping the ZIP’s original folder structure). Verified API 36 SHA-256: `65d9f1dff01c99f851849c795db45e477f2f806c5957ccffdec3e98be336a5c5`. The older run 48808932043 is a baseline only; its 0.81 label does not mean it includes the amendment. Preview packages use separate application IDs; Play cannot update the preview in place.
- No signing keys in the repository. Owner-controlled upload signing only; verify against the upload certificate registered in Play Console. If version code 81 is already used in Play Console, take the next free code and rebuild/verify rather than editing the bundle. The emulator test keys are not upload keys.
- Evidence: both candidate jobs (API 26 and API 36) passed. The 76 emulator journeys are from the separate 0.81 preview. No ARM phone, physical upgrade or Play delivery is verified. Documentation-only edits do not require a rebuild. If the final in-app policy or other packaged content changes, rebuild and reverify before signing.

## Copy to stage for review

**Title**: Lilyly

**Short description**: A private cycle tracker, journal and grimoire for the rhythms of your days.

**Full description**:

Open Lilyly to the moon, your cycle and a place to check in. Your daily page is a starting point for noticing patterns, making a journal page or keeping a small ritual. See what you’ve recorded on a day, from sleep and mood to cycle observations.

In the Cycle Garden, find everyday or less common symptoms, add wording that fits you, and revisit the days you logged them. Keep separate dated notes in the Pregnancy notebook. If you want to share a record of one symptom, export an unencrypted text copy of its selected dates and optional intensity, without notes or other symptoms.

Make a scrapbook with photos and words, save a passage from a book you brought into the Reading Nook, or arrange a tarot spread of your own. Use Sanctuary for check-ins and medication notes. Lilyly has no account; entries stay on your device, with optional app lock and password-encrypted backup. Copies you save or share outside the app are managed separately.

Lilyly is not a medical device and does not diagnose, treat, cure or prevent any medical condition. Its cycle estimates are not a method of contraception. Seek advice from a healthcare professional for diagnosis or treatment.

**Testing release notes**: This test build includes the expanded Cycle symptom library and lets you save a text copy of one symptom’s dates and optional intensity without including other entries. Test with made-up data and keep your existing preview installed.

## Phone screenshots prepared

Four actual 0.81 screens were captured with synthetic data, checked at 1080 × 1920 portrait, and packaged for review: Home, Cycle calendar, Journal and Reading Nook. The current set does not show the symptom export action. Capture that separately if adding it to the listing; use synthetic data and keep file destinations out of frame. Verify distribution rights and [Google Play preview asset specs](https://support.google.com/googleplay/android-developer/answer/9866151) before staging.

Keep the original Lilyly motif for the 512 × 512 store icon and 1024 × 500 feature graphic. Verify the actual image dimensions and rights before staging. A listing-only change does not require rebuilding the app.

## Play Console sequence

1. Confirm account owner access, whether the account can create a closed test, any owner identity/device verification, the app package, and the registered upload certificate. Use the owner's verified publisher identity and approved public support contact. Do not use a private address as an unapproved public contact.
2. Stage screenshots with synthetic data, approved icon/feature art, and a public privacy-policy URL matching the in-app policy and publisher. Confirm asset distribution rights. Complete the [health declaration](https://support.google.com/googleplay/android-developer/answer/14738291) for actual reproductive health, mental health, sleep and medication features. Review Data safety, content rating, audience, ads and app access against the signed build. Use [PUBLISH.md](PUBLISH.md) for the disclosure worksheet; test that the privacy policy loads without authentication. The [hostable privacy draft](privacy-draft.html) now documents the 0.81 symptom export; its disclosure matches the warning in the export dialog and the amended Settings notice on this branch. Before uploading, replace the public contact placeholders and confirm the final policy text or link is available from Settings, not just in a feature dialog. Verify permissions and declarations on the exact staged bundle.
3. Stage the signed AAB for internal or closed testing. Internal testing is optional; it does not start the mandatory closed-test clock. If the [new personal account rule](https://support.google.com/googleplay/android-developer/answer/14151465) applies, run a closed test with at least 12 continuously opted-in testers for 14 days and collect genuine feedback before applying for production. Anyone moving from internal to closed testing must [leave the internal test first](https://support.google.com/googleplay/android-developer/answer/9845334). No test accounts or results should be invented.
4. Keep the existing preview and private records intact. On one ARM phone, install a Play test build, make synthetic entries, then verify the next Play build upgrades them without data loss. Run the [device protocol](DEVICE-TEST-PROTOCOL.md) and check the Play pre-launch report. Compare any preview migration only via encrypted backup/restore; never uninstall the preview before checking the transfer.
5. Fix any blockers, then apply for production. Record actual evidence from Play Console, not estimates or a promised review date.

## Pricing decision before distribution

Confirm the owner’s choice before offering the app for free or charging for download. [Google Play does not let a package already offered free switch to a paid download](https://support.google.com/googleplay/android-developer/answer/6334373); optional future in-app purchases are a separate choice. [Paid downloads require purchase by closed testers, unlike internal testers](https://support.google.com/googleplay/android-developer/answer/9845334). No pricing decision is recorded.

## Tester handoff checklist

- Confirm the tester has opted in with the Google account permitted on the testing track and installed the Play build.
- Log two synthetic Cycle symptoms and a separate journal note. Check that a text copy includes only the chosen symptom and dates. Keep private information out of any screenshot or feedback.
- Try the app lock, large text, and notification permission on the physical device. Save and restore a synthetic encrypted backup in a separate test install using the device protocol.
- Record phone model, Android version, installed build, feature tested, steps, expected and actual behavior. Ask before sharing logs or screenshots outside the test group.
