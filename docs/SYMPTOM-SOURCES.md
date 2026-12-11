# Symptom catalogue, 0.33

Reviewed 20 November 2026. Curated observation vocabulary, not a diagnostic instrument or an exhaustive DSM/ICD checklist. No questionnaires or diagnostic scoring are reproduced. Labels use plain-language paraphrases. Users can add any custom observation. Unchecked means unrecorded, not absent. Nothing is assigned to a diagnosed/exploring profile from symptom selections. Autism includes traits and support needs, not just distress; stimming and interests are not classified as illness.

## Source map

- Period pain and general cycle context: https://www.nhs.uk/conditions/periods/period-problems/
- Bleeding details: https://www.nhs.uk/conditions/heavy-periods/
- Endometriosis, bowel/urinary symptoms and diary context: https://www.nice.org.uk/guidance/ng73/chapter/Recommendations and https://www.nhs.uk/conditions/endometriosis/
- PCOS: NHS https://www.nhs.uk/conditions/polycystic-ovary-syndrome-pcos/ (redirects to updated PMOS terminology; retain familiar PCOS for discoverability). Hair/skin changes are longer-term observations, not daily diagnostic tests. Body-image distress is contextual, not a defining criterion.
- PMS/PMDD: https://www.nhs.uk/conditions/pmdd-premenstrual-dysphoric-disorder/
- Pelvic-pain observations and care wording: https://www.nhs.uk/symptoms/pelvic-pain/
- OCD themes/internal compulsions: https://iocdf.org/about-ocd/ and https://www.nhs.uk/mental-health/conditions/obsessive-compulsive-disorder-ocd/symptoms/
- Depression (including physical and social presentation): https://www.nimh.nih.gov/health/publications/depression and https://www.nhs.uk/mental-health/conditions/depression-in-adults/symptoms/
- ADHD: https://www.nimh.nih.gov/health/publications/adhd-what-you-need-to-know
- Autism sensory, communication, routine and interests: https://www.nhs.uk/conditions/autism/signs-in-adults/
- Autism associated/lived experiences: https://www.autism.org.uk/advice-and-guidance/mental-health/autistic-fatigue/autistic-adults and https://www.autism.org.uk/advice-and-guidance/mental-health/anxiety and https://www.autism.org.uk/advice-and-guidance/diagnosis/before-diagnosis/signs-that-a-child-or-adult-may-be-autistic
- BPD: https://www.nimh.nih.gov/health/publications/borderline-personality-disorder
- GAD: https://www.nimh.nih.gov/health/publications/generalized-anxiety-disorder-gad
- PTSD/C-PTSD: https://www.nhs.uk/mental-health/conditions/ptsd-post-traumatic-stress-disorder/
- Panic: https://www.nimh.nih.gov/health/publications/panic-disorder-when-fear-overwhelms
- Bipolar: https://www.nimh.nih.gov/health/publications/bipolar-disorder
- Eating distress: https://www.nimh.nih.gov/health/publications/eating-disorders

## Interpretation and limits

Symptoms overlap. Identical observation strings deduplicate within a log; selecting a group does not label the cause. Checking a symptom neither confirms diagnosis nor sets a numeric severity rating. Occurrence, duration, impairment, differential causes and clinical assessment are not inferred. OCD intrusive content is not equated with intent. Normal spiritual practices are not OCD compulsions; the group describes distressing repetitive acts, not beliefs. Associated lived experiences are explicitly labelled. Sciatic pain is retained from the old catalogue under other observations, not asserted as an endometriosis hallmark. Activity, supplement, test and contraception entries are contextual records, not recommendations. Profile condition suggestions are names only, not diagnostic claims; typed entries remain unrestricted. This catalogue does not cover every psychiatric condition or every person's experience.

## Compatibility

No storage or encryption changes. Existing CycleLog.selections and MentalCheckIn.feelings string sets remain intact, including unknown/custom labels. Both are already part of encrypted persistence and backups. Existing profile text is preserved. New app version code 33; signer-scoped preview package and signing-cache mechanism retained. The 0.32 cache key was missing on 20 November; the first build deliberately stopped rather than claiming compatibility. 0.33 therefore uses a separate signer-scoped installation labelled Lilyly · Symptoms. Transfer uses encrypted export/restore, never uninstalling the old app. CI records compatibility, builds the old code, seeds synthetic cycle/mental/profile records, installs the new APK in place and checks those records, then clears only emulator data and restores the old-format encrypted backup. In-place testing uses a rebuilt baseline signed with the new test key, not the installed 0.32 signer. A repository secret LILYLY_PREVIEW_KEY_BASE64 can provide durable owner-held preview signing; until configured a cache is not a permanent key backup. Full device journeys test new group selection and historical edits. Never uninstall or clear app storage as an update workaround.

## Expanded reproductive observations

See [the full checklist and sources](REPRODUCTIVE-OBSERVATIONS.md) for the extended cycle, pregnancy, postpartum, pelvic-health and menopause catalog.
