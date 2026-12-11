package com.lilyly.app

private val observationAliases = mapOf(
    "Excess saliva" to "ptyalism excessive saliva lots of spit drooling",
    "Metallic taste" to "dysgeusia tastes like metal iron taste",
    "Tingling fingers at night" to "pins and needles carpal tunnel numb fingers",
    "Numb hands" to "carpal tunnel numbness hand numb",
    "Pelvic girdle pain" to "SPD symphysis pubis dysfunction PGP",
    "Pubic bone pain" to "symphysis pubis SPD",
    "Itchy palms or soles" to "itchy hands itchy feet cholestasis ICP",
    "Haemorrhoids" to "hemorrhoids piles",
    "Diarrhea" to "diarrhoea loose stool runny poo",
    "Pain passing stool" to "pain when pooping pain pooing dyschezia bowel movements",
    "Pain passing urine" to "burning when peeing dysuria pain with urination",
    "Waking to urinate" to "nocturia peeing at night",
    "Leaking urine with cough or laugh" to "stress incontinence pee leakage",
    "Leaking urine before reaching toilet" to "urge incontinence pee leakage",
    "Sensation of a vaginal bulge" to "prolapse something coming down",
    "Vulval itching" to "vulvar itching itchy vulva genital itch",
    "Vulval skin colour change" to "vulvar skin color change",
    "Vulval burning or stinging" to "vulvar burning vulvodynia raw vulva",
    "Pain deep inside during sex" to "deep dyspareunia",
    "Pain at vaginal opening during sex" to "painful penetration superficial dyspareunia",
    "Pelvic muscles tighten with penetration" to "vaginismus",
    "Grey discharge" to "gray discharge",
    "Egg-white mucus" to "egg white stretchy cervical mucus EWCM",
    "Hot flushes" to "hot flashes vasomotor symptoms",
    "Noticeable heartbeat" to "palpitations pounding heartbeat heart flutter",
    "Bleeding after menopause" to "postmenopausal bleeding spotting after menopause",
    "Postpartum bleeding (lochia)" to "postnatal discharge bleeding after birth",
    "Caesarean scar pain" to "cesarean pain c-section scar pain c section",
    "Breast fullness or engorgement" to "breast engorgement chestfeeding",
    "Leaking milk" to "breastmilk leaking chestfeeding",
    "Baby moving less than usual" to "reduced fetal movement reduced foetal movement reduced kicks",
    "Watery fluid leaking in pregnancy" to "waters breaking amniotic fluid leaking water broke",
    "Itching without rash" to "pruritus itchy without rash",
    "Craving non-food items" to "pica craving clay paper chalk",
    "Ringing in ears" to "tinnitus ears ringing",
    "Facial dark patches" to "melasma chloasma mask of pregnancy",
    "Dark line on abdomen" to "linea nigra dark belly line",
    "Sensitive teeth" to "tooth sensitivity",
    "Fever of 38°C or higher" to "100.4 f fever high temperature",
    "Burning mouth sensation" to "burning tongue oral burning",
    "Unable to pass urine" to "urinary retention cannot pee"
)

private val normalizer = Regex("[^\\p{L}\\p{N}]+")
internal fun observationSearchKey(text: String): String =
    normalizer.replace(java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"),"").lowercase(java.util.Locale.ROOT)," ").trim()
internal fun matchesObservation(label: String, query: String): Boolean =
    matchesObservationText(label+" "+observationAliases[label].orEmpty(),query)

internal fun matchesObservationText(text: String, query: String): Boolean {
    val key=observationSearchKey(query)
    if (key.isEmpty()) return true
    val haystack=observationSearchKey(text)
    if (haystack.contains(key)) return true
    val terms=key.split(' ')
    if (terms.size==1) return false
    val words=haystack.split(' ')
    return terms.all { term -> words.any { it.startsWith(term) } }
}

/** Shortcut from the person's own saved entries, never a suggestion or a carried-forward choice. */
internal fun recentObservationLabels(
    records: List<Pair<java.time.LocalDate, Set<String>>>,
    through: java.time.LocalDate,
    days: Long = 30,
    limit: Int = 14
): List<String> = records.asSequence()
    .filter { (date, _) -> !date.isAfter(through) && date.isAfter(through.minusDays(days)) }
    .sortedByDescending { it.first }
    .flatMap { it.second.sorted().asSequence() }
    .filter(String::isNotBlank)
    .distinct()
    .take(limit)
    .toList()
