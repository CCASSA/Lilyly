# Release decision record

The build checks are technical evidence only. Review the final bundle on a Play testing track before making it public.

| Gate | What to verify | Evidence still required |
|---|---|---|
| Existing install | Upgrade a test install signed by the Play app signing key. Open a saved notebook, cycle log, medication schedule and imported book after updating. | Play-delivered installation on physical hardware; a debug keystore cannot substitute. |
| Privacy | Lock while a journal page is open, return from Recents, rotate and send a share intent while locked. Test both biometric authentication and the configured PIN fallback. | Real Samsung device, including notification denied and lock enabled. |
| Accessibility | TalkBack can name the Cycle calendar dates, scrapbook tools and Reading Nook navigation. At maximum supported text size the user can reach Save with the keyboard open. | Physical-device review and fixes for any blockers. |
| Recovery | Create a synthetic journal with media and a book, export an encrypted backup, and verify wrong-password rejection and successful restoration to a separate installation. | Keep the original install until media and record counts have been checked. |
| Content | Audit listing claims, privacy disclosures, licenses, dependencies and packed release assets. Do not advertise planned features as implemented. | Public publisher contact, rights review and matching live privacy policy. |
| Store review | Check the uploaded AAB’s app signing certificate, release version code, device coverage, native-library compatibility, content rating and Play pre-launch report. | Publisher’s authenticated Play Console. |

## Samsung check with synthetic data

1. Update the matching preview in place; do not uninstall an existing installation. If the previews install separately, export an encrypted backup in the old app and use **Restore from backup → Merge backup** in the new one. Verify a made-up notebook entry and its media before trusting a merge.
2. On a made-up scrapbook page, position and rotate a nonprivate photo. Export a canvas PNG, reopen it in Files or Gallery and compare its composition. The PNG is not protected by Lilyly’s lock; delete the synthetic export after the check if you do not want it.
3. At large system text size, search and check a symptom, return to the daily log and verify its Save action remains reachable. Use TalkBack to confirm the checkbox state and calendar date are announced.
4. With notifications denied, check that manual records still work. If testing a generic reminder, use a made-up entry and remove it afterward. Do not rely on this preview for a time-critical reminder.

## Full product scope that remains

The release preflight does not retire the larger roadmap. Remaining areas include expanded pregnancy/TTC experiences, contraception timelines, schedules beyond weekdays, medication correlations, multi-page scrapbook export, advanced EPUB highlighting, broader reference content and accessibility polish. See ../COMPLETION-GATES.md for the complete working list.
