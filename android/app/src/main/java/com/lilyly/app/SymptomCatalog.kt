package com.lilyly.app

/** Labels are persisted verbatim for compatibility with pre-0.33 records and backups.
 * Shared observations deliberately use the same label: choosing them in two groups
 * records one observation, not two diagnoses. See docs/SYMPTOM-SOURCES.md. */
internal data class TrackingGroup(val id: String, val title: String, val note: String, val choices: List<String>, val source: String = "")
private fun group(id: String, title: String, note: String, choices: String, source: String = "") =
    TrackingGroup(id, title, note, choices.split("|"), source)

internal val cycleTrackingGroups = listOf(
    group("body", "Period pain & body", "Record what you notice, including symptoms outside bleeding days.",
        "Cramps|Pelvic pain|Sharp pelvic pain|Pelvic pressure|Back pain|Body aches|Joint pain|Headache|Migraine|Breast tenderness|Breast swelling|Bloating|Nausea|Fatigue|Acne|Pain with movement|Pain affecting sleep|Pain affecting daily activities",
        "https://www.nhs.uk/conditions/periods/period-problems/"),
    group("bleeding", "Bleeding details", "Set your flow on the daily log. These details add context; they do not change your period dates.",
        "Blood clots|Clots larger than 2.5 cm|Bleeding through clothes or bedding|Changing protection every 1–2 hours|Using double protection|Bleeding longer than 7 days|Bleeding between periods|Bleeding after sex|Bleeding disrupting activities",
        "https://www.nhs.uk/conditions/heavy-periods/"),
    group("endo", "Endometriosis", "Track symptoms for a discussion with your clinician. These observations can have other causes; this is not a diagnostic checklist.",
        "Pelvic flare|Severe period pain|Pelvic pain between periods|Sharp pelvic pain|Back pain|Bowel pain|Pain passing stool|Bladder pain|Pain passing urine|Pain during sex|Pain after sex|Bloating|Fatigue|Nausea|Constipation|Diarrhea|Blood in urine|Blood in stool|Pain affecting sleep|Pain affecting daily activities",
        "https://www.nice.org.uk/guidance/ng73/chapter/Recommendations"),
    group("pcos", "PCOS · polycystic ovary syndrome", "Some changes develop over weeks or months. Record what you notice today; Lilyly does not infer hormones, cysts or ovulation from symptoms.",
        "Irregular periods|Long gap between periods|Acne|Oily skin|Increased facial or body hair|Scalp hair thinning|Weight change noticed|Fatigue|Low mood|Anxious|Body-image distress",
        "https://www.nhs.uk/conditions/polycystic-ovary-syndrome-pcos/"),
    group("pms", "PMS / PMDD · premenstrual changes", "Track throughout the month, including days you feel well. Timing and impact matter; selecting symptoms does not diagnose PMDD.",
        "Mood swings|Tearful|Irritable|Angry|Anxious|Low mood|Hopeless|Overwhelmed|Feeling out of control|Less interest in usual activities|Difficulty concentrating|Fatigue|Increased appetite|Food cravings|Difficulty falling asleep|Sleeping more than usual|Breast tenderness|Bloating|Joint pain|Body aches|Relationship strain|Daily tasks feel difficult|Suicidal thoughts",
        "https://www.nhs.uk/conditions/pmdd-premenstrual-dysphoric-disorder/"),
    group("feelings", "Mood & feelings", "Positive, difficult and mixed feelings all belong here.",
        "Happy|Calm|Confident|Affectionate|Hopeful|Connected|Anxious|Sad|Irritable|Angry|Sensitive|Overwhelmed|Numb|Low mood|Tearful|Restless|Need space"),
    group("energy", "Energy, focus & sleep", "Personal observations, not proof that your cycle caused them.",
        "Energetic|Usual energy|Tired|Exhausted|Focused|Distracted|Brain fog|Difficulty concentrating|Forgetful|Difficulty falling asleep|Waking during the night|Waking too early|Sleeping more than usual|Unrefreshing sleep|Nightmares"),
    group("gut", "Digestion & bladder", "Do not assume new bowel or urinary symptoms are caused by a period.",
        "Constipation|Diarrhea|Bloating|Nausea|Vomiting|Gas|Digestive discomfort|Bowel pain|Pain passing stool|Bladder pain|Pain passing urine|Frequent urination|Urgent need to urinate|Blood in urine|Blood in stool",
        "https://www.nhs.uk/symptoms/pelvic-pain/"),
    group("appetite", "Cravings & appetite", "Changes you notice in your own appetite.",
        "Sweet|Salty|Carbs|Food cravings|Increased appetite|Decreased appetite|Feeling full quickly|Specific craving"),
    group("mucus", "Discharge & cervical mucus", "Observations alone do not confirm ovulation. New unusual discharge or pain deserves clinical advice.",
        "Dry|Sticky|Creamy|Watery|Egg-white mucus|Unusual discharge|Vaginal dryness|Vaginal irritation"),
    group("sex", "Sex & desire", "Optional context, only if useful to you.",
        "Sex|Protected sex|Unprotected sex|Solo|Low libido|High libido|Pain during sex|Pain after sex"),
    group("movement", "Movement & rest", "Activities and context, not symptoms.",
        "Exercise|Walking|Running|Rest|Strenuous activity|Meditation"),
    group("routine", "Stress & routine changes", "Context for patterns; association is not causation.",
        "Illness|Stress|Travel|Sleep disruption|Major routine change"),
    group("contraception", "Contraception", "Record use here; change your prediction context in Cycle settings.",
        "Pill taken|Missed pill|Patch changed|Ring changed|Contraceptive injection|Emergency contraception"),
    group("tests", "Pregnancy & ovulation tests", "Your recorded result, not an app interpretation.",
        "Pregnancy test positive|Pregnancy test negative|Pregnancy test unclear|Ovulation test positive|Ovulation test negative|Ovulation test unclear"),
    group("supplements", "Supplements", "Only record what you chose or were prescribed. This is not a recommendation.",
        "Iron|Magnesium|Folic acid|Vitamin D|Calcium"),
    group("other", "Other body observations", "These are not specific to a period or endometriosis. Keep other possible causes in mind.",
        "Sciatic pain|Dizziness|Feeling faint|Sweating|Chills|Tingling|Muscle tension")
) + reproductiveTrackingGroups

internal val mindTrackingGroups = listOf(
    group("feelings", "Everyday feelings", "There is room for more than one feeling.",
        "Calm|Happy|Connected|Hopeful|Anxious|Sad|Overwhelmed|Irritable|Numb|Empty|Sensory overload|Disconnected|Tired|Restless|Focused|Need space|Content|Supported|Proud|Lonely|Tearful"),
    group("ocd", "OCD · obsessive-compulsive disorder", "Includes internal compulsions. Unwanted intrusive thoughts are not the same as wanting to act. A theme alone is not a diagnosis. Skip tracking if it becomes a checking ritual.",
        "Unwanted intrusive thoughts|Unwanted intrusive images|Unwanted intrusive urges|Contamination fears|Fear of accidentally causing harm|Unwanted harm-related thoughts|Unwanted sexual thoughts|Religious or moral doubts|Need for things to feel just right|Distressing uncertainty|Repeated checking|Repeated washing or cleaning|Repeating actions|Counting rituals|Ordering or arranging rituals|Mental reviewing|Mental neutralising or undoing|Repetitive reassurance seeking|Compulsive confessing|Avoiding obsession triggers|Checking my own feelings or reactions|Rituals taking up time|Distress when resisting rituals|Shame about intrusive thoughts",
        "https://iocdf.org/about-ocd/"),
    group("mdd", "MDD · major depressive disorder", "Emotional, physical and daily-life experiences. These also occur in other conditions; this list does not establish an episode.",
        "Low mood|Empty|Hopeless|Less interest in usual activities|Less pleasure in activities|Feeling worthless|Excessive guilt|Feeling helpless|Irritable|Tearful|Restless|Fatigue|Feeling slowed down|Moving or speaking slowly|Difficulty concentrating|Forgetful|Difficulty making decisions|Difficulty falling asleep|Waking during the night|Waking too early|Sleeping more than usual|Decreased appetite|Increased appetite|Weight change noticed|Body aches|Headache|Digestive discomfort|Constipation|Low libido|Withdrawing from people|Daily tasks feel difficult|Thoughts about death|Suicidal thoughts",
        "https://www.nimh.nih.gov/health/publications/depression"),
    group("adhd", "ADHD · attention & executive function", "Notice attention, activity and everyday functioning. These observations are not unique to ADHD.",
        "Distracted|Difficulty sustaining attention|Missing details|Losing track in conversations|Difficulty following instructions|Unfinished tasks|Difficulty organising|Putting off demanding tasks|Losing belongings|Forgetful|Difficulty planning time|Difficulty starting tasks|Difficulty switching tasks|Restless|Fidgeting|Difficulty sitting still|Talking more than intended|Interrupting|Difficulty waiting|Acting before thinking|Seeking immediate rewards|Difficulty winding down|Sleep disruption",
        "https://www.nimh.nih.gov/health/publications/adhd-what-you-need-to-know"),
    group("autism", "Autism · sensory & daily experiences", "Autism is a neurodevelopmental difference, not an illness to cure. Includes associated and lived experiences such as masking fatigue and shutdown; not every item is a diagnostic feature.",
        "Sensory overload|Sensitive to sound|Sensitive to light|Sensitive to textures|Sensitive to smells|Sensitive to tastes|Seeking sensory input|Reduced sensitivity to sensations|Need to stim|Suppressing stimming|Masking effort|Exhausted after socialising|Distress with changes|Difficulty with transitions|Difficulty reading social cues|Difficulty finding words|Speech less accessible|Difficulty identifying feelings|Need quiet recovery time|Meltdown|Shutdown|Burnout-like exhaustion|Focused on special interests|Misunderstood by others|Difficulty with daily tasks",
        "https://www.autism.org.uk/advice-and-guidance/mental-health/autistic-fatigue/autistic-adults"),
    group("bpd", "BPD · borderline personality disorder", "Record experiences in your own terms. No judgement, personality score or automatic diagnosis.",
        "Fear of abandonment|Rejection sensitivity|Rapid emotional shifts|Intense emotions|Empty|Uncertain sense of self|Relationship strain|Sudden shifts in feelings toward others|Angry|Difficulty settling after anger|Impulsive urges|Impulsive actions|Disconnected from myself|Surroundings feel unreal|Suspicious when stressed|Lonely|Self-harm urges|Suicidal thoughts",
        "https://www.nimh.nih.gov/health/publications/borderline-personality-disorder"),
    group("gad", "GAD · generalised anxiety disorder", "Includes physical anxiety experiences. New physical symptoms should not automatically be attributed to anxiety.",
        "Hard-to-control worry|Worry across many areas|Feeling on edge|Restless|Difficulty relaxing|Irritable|Difficulty concentrating|Mind going blank|Fatigue|Muscle tension|Body aches|Headache|Stomach discomfort|Trembling|Muscle twitching|Sweating|Dizziness|Difficulty swallowing|Frequent urination|Difficulty falling asleep|Waking during the night",
        "https://www.nimh.nih.gov/health/publications/generalized-anxiety-disorder-gad"),
    group("trauma", "PTSD / C-PTSD · trauma experiences", "No need to describe the event. Record only what feels useful and manageable.",
        "Flashbacks|Unwanted trauma memories|Nightmares|Distress at reminders|Avoiding reminders|Feeling on guard|Startled easily|Difficulty sleeping|Difficulty concentrating|Irritable|Angry|Numb|Less interest in usual activities|Disconnected from myself|Surroundings feel unreal|Gaps in recall|Shame|Excessive guilt|Negative beliefs about myself|Difficulty trusting|Difficulty feeling close to others|Difficulty regulating emotions|Body aches|Stomach discomfort",
        "https://www.nhs.uk/mental-health/conditions/ptsd-post-traumatic-stress-disorder/"),
    group("panic", "Panic & physical anxiety", "A panic attack does not by itself mean panic disorder. New severe chest pain, fainting or breathing difficulty needs urgent medical help.",
        "Sudden intense fear|Fear of losing control|Sense of impending doom|Fear of another panic attack|Avoiding places after panic|Racing heart|Trembling|Sweating|Chills|Breathing feels difficult|Dizziness|Feeling faint|Tingling|Numb hands|Chest discomfort|Nausea|Stomach discomfort",
        "https://www.nimh.nih.gov/health/publications/panic-disorder-when-fear-overwhelms"),
    group("bipolar", "Bipolar · mood & activation", "Track changes from your usual self, including duration in your notes. Lilyly does not label mania or hypomania. Depression experiences are also in MDD.",
        "Unusually elevated mood|Unusually high energy|Much less need for sleep|Racing thoughts|Talking faster than usual|Feeling unusually powerful or important|Increased activity|Distracted|Irritable|Impulsive spending|Risk-taking urges|Increased sexual interest|High energy with low mood|Low mood|Fatigue|Hopeless",
        "https://www.nimh.nih.gov/health/publications/bipolar-disorder"),
    group("eating", "Eating & body-image distress", "Optional, non-numeric observations. No calories, weights, methods or targets are requested.",
        "Distress about body image|Fear around eating|Restricting food|Feeling out of control while eating|Eating in secret|Guilt after eating|Urge to compensate after eating|Avoiding food textures|Fear of choking or vomiting|Low interest in food|Avoiding meals with others",
        "https://www.nimh.nih.gov/health/publications/eating-disorders"),
    group("sleep", "Sleep, body & daily functioning", "These may accompany many conditions and can also have separate physical causes.",
        "Difficulty falling asleep|Waking during the night|Waking too early|Sleeping more than usual|Unrefreshing sleep|Nightmares|Fatigue|Headache|Body aches|Muscle tension|Digestive discomfort|Increased appetite|Decreased appetite|Low libido|Difficulty with daily tasks|Difficulty asking for help|Need space"),
    group("pms", "PMS / PMDD · cycle-linked experiences", "Use Cycle to record dates and bleeding as well. Symptoms alone do not establish PMDD; shared symptoms are recorded once per check-in.",
        "Mood swings|Irritable|Angry|Tearful|Anxious|Low mood|Hopeless|Overwhelmed|Feeling out of control|Less interest in usual activities|Difficulty concentrating|Fatigue|Food cravings|Sleep disruption|Bloating|Breast tenderness|Joint pain|Suicidal thoughts",
        "https://www.nhs.uk/conditions/pmdd-premenstrual-dysphoric-disorder/")
)

internal fun matchingTrackingGroups(
    groups: List<TrackingGroup>, query: String, catalog: String = "",
    language: ObservationLanguage = ObservationLanguage()
): List<TrackingGroup> {
    val q = observationSearchKey(query)
    if(q.isEmpty()) return groups
    return groups.mapNotNull { group ->
        val titles=listOf(group.title,language.title(catalog,group)).distinct().map(::observationSearchKey)
        if(titles.any { it.startsWith(q) || it.contains(" $q") }) group
        else group.choices.filter { language.matches(it,q) }.takeIf { it.isNotEmpty() }?.let {group.copy(choices=it)}
    }
}

internal val conditionNames = listOf("Autism", "ADHD", "OCD", "Major depressive disorder (MDD)",
    "Borderline personality disorder (BPD)", "Generalised anxiety disorder (GAD)", "PTSD", "Complex PTSD (C-PTSD)",
    "Panic disorder", "Social anxiety disorder", "Bipolar I disorder", "Bipolar II disorder", "Cyclothymia",
    "Persistent depressive disorder", "PMDD", "Anorexia nervosa", "Bulimia nervosa", "Binge-eating disorder", "ARFID",
    "Dissociative disorder", "Schizophrenia", "Schizoaffective disorder", "Body dysmorphic disorder",
    "Hoarding disorder", "Trichotillomania", "Skin-picking disorder", "Tourette syndrome", "Insomnia")
