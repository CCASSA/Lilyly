# Reproductive observations: independent review handoff

**Status: Not clinically reviewed or localized.** This packet describes the vocabulary and UI in the English preview, not instructions for managing symptoms. It has no personal data, case histories, or real screenshots. Nothing has been sent to a reviewer.

For a country-scoped starting point, see the [Namibia English maternity care pilot](NAMIBIA-ENGLISH-CARE-PILOT.md).

## Start with the two parts that could cause harm if misunderstood

1. **Care messages:** review the exact copy and triggering paths in [ReproductiveCareNote.kt](../../android/app/src/main/java/com/lilyly/app/ReproductiveCareNote.kt) and [ObservationCareNote in SymptomPicker.kt](../../android/app/src/main/java/com/lilyly/app/SymptomPicker.kt). Evaluate urgency, intended audience, conditional qualifiers, and whether the available fallback is realistic in each publication region. Contrast urgent and routine wording. Walk through pregnancy not yet confirmed, optional pregnancy mode, postpartum history, and selections that trigger overlapping messages. Check the generic support message as well as the maternity rules. No selections can establish a diagnosis or whether a person has an emergency.
2. **Estimates and records:** verify that period/fertility dates, home test entries, waking temperatures and reported due dates are distinguished everywhere. Review the wording separately from the underlying display rules described in [Cycle estimate display](../CYCLE-ESTIMATE-DISPLAY.md). Confirm it never implies a safe day for contraception, confirmation of ovulation, or a reason to delay seeking care. A cautious display guard is not clinical validation.

## Review the vocabulary and its sources

From the repository root, run:

```sh
python3 tools/generate_reproductive_review.py
python3 tools/generate_reproductive_review.py --check
```

This produces `docs/review/reproductive-labels.csv` (UTF-8). Preview 0.67 contains **45 Cycle groups, 360 distinct saved labels, and 601 label–group pairs**. A repeated review key means the same saved label appears in several groups. Treat group membership and the corresponding source URL as context, not as proof that a label is specific to any condition. A blank URL needs separate review rather than an assumed citation. The care-message path column is an index to the code above, not a recommendation or the entire condition. For additional source links and context, use the [reproductive observations reference](../REPRODUCTIVE-OBSERVATIONS.md) and [existing symptom sources](../SYMPTOM-SOURCES.md).

Copy the CSV before editing. For each reviewed item, record the target language/region, disposition (keep, revise, split, remove from group, source needed), proposed wording, source URL and date, reviewer role, and whether it blocks release. Review overlap and missing concepts, but avoid giving the checklist a diagnostic score. Keep clinical review of the message paths separate from language and accessibility review.

## Localization and hardware checks

- Use plain-language review by a native speaker in each intended region, including what people actually type for body parts and bleeding, common alternate spellings, polite and ordinary terms, and meanings that change between countries. Test menu length, fluid large text, TalkBack and keyboard focus on a real Android phone. An English alias is not a translation.
- Preserve access without requiring someone to disclose their sex or gender, a period, pregnancy, diagnosis, or anatomy. Check vocabulary across first periods, menopause, surgical and hormonal contexts, pregnancy loss, postpartum, and lactation. Check skin-tone-dependent descriptions for alternatives beyond color alone.
- A localized display label must not replace the canonical value already kept in logs. Test older records and backups across locale changes. Keep custom observations private and unchanged. Never auto-copy a past observation into a new log or present a suggestion as a bodily fact.
- Use synthetic walkthroughs only. Record build, device, Android version, locale and settings for each result. Localized urgency wording, independent review of core health claims, physical device results and store declarations remain signoff gates. Do not infer coverage for additional countries from a single language pass.

## Language pack boundary

Keep translations in source-reviewed JSON assets under `android/app/src/main/assets/observation-languages/<bcp47-tag-in-lowercase>.json` only after approval. Version 1 supports three string-to-string objects: `labels` (keyed by the saved canonical label), `search` (optional additional searchable terms for that label) and `groupTitles` (keyed as `cycle:<group-id>` or `sanctuary:<group-id>`). Missing terms display the existing English wording; search still accepts the canonical words and existing English aliases. Translated checkbox text is presentation only; copied logs store the original label. Missing or unsupported packs leave the app unchanged.

Do not use this pack for urgent copy, notes, controls or a claim of full app localization. Those need their own independently reviewed Android translations and locale-specific launch checks. No production translations are supplied. The proof in tests uses invented words, not clinical or multilingual content.
