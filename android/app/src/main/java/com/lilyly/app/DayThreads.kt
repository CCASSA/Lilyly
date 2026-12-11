package com.lilyly.app

import java.time.LocalDate

val dayThreadCategories=listOf("Cycle","Sanctuary","Sleep","Medication","Pages","Therapy","Tarot","Rituals","Reading")
data class DayThread(val key:String,val date:String,val category:String,val title:String,val detail:String,val pageId:String="",val bookId:String="",val bookPosition:Int=0)
/** Dates reflect recorded local dates; no timezone or missing-observation inference. */
fun dayThreads(cycles:List<CycleLog>,mind:List<MentalCheckIn>,sleeps:List<SleepRecord>,medications:List<Medication>,doses:List<MedicationLog>,pages:List<JournalEntry>,therapy:List<TherapyNote>,tarot:List<TarotReading>,books:List<LibraryBook> = emptyList(),goals:List<TherapyGoal> = emptyList()):List<DayThread> = buildList {
    goals.forEach {goal ->goal.reflections.forEach {row ->
        add(DayThread("goal:${goal.id}:${row.id}",row.recordedAt.take(10),"Therapy","Goal · ${goal.title}","${row.state}\n${row.body}",goal.journalId))
    }}
    books.forEach {book ->book.sessions.forEach {session ->
        val started=runCatching {java.time.OffsetDateTime.parse(session.startedAt)}.getOrNull()
        if(started!=null && session.seconds>0 && session.lastPosition in 0 until book.units)
            add(DayThread("reading:${book.id}:${session.id}",started.toLocalDate().toString(),"Reading",book.title,
                "${readingDuration(session.seconds)} with the reader open · session start ${started.toLocalTime().toString().take(5)} ${started.offset}\n${if(book.format=="PDF") "Pages" else "Sections"} ${session.firstPosition+1} → ${session.lastPosition+1}\nFiled under the session's recorded start date; may span midnight.",
                bookId=book.id,bookPosition=session.lastPosition))
    }}
    cycles.forEach {r -> add(DayThread("cycle:${r.id}",r.date,"Cycle","Your cycle log",buildList {
        add("Flow · ${r.flow}")
        if(r.spotting)add("Spotting")
        if(r.period && r.periodStartMark != PeriodStartMark.AUTOMATIC)add(r.periodStartMark.label)
        if(r.contraceptionOnDate != CycleContraception.NOT_RECORDED)add("Contraception recorded · ${r.contraceptionOnDate.label}")
        r.methodChanges.forEach { add(it.label) }
        if(r.wakingTemperature.isNotBlank())add("Waking temperature · "+r.wakingTemperature+" °C")
        addAll(r.recordedHomeTests())
        if(r.selections.isNotEmpty())add(r.selections.sorted().joinToString(" · "))
        if(r.symptoms.isNotBlank())add(r.symptoms)
        if(r.ratingsRecorded)add("Mood ${r.mood}/10 · energy ${r.energy}/10 · pain ${r.pain}/10")
        if(r.notes.isNotBlank())add(r.notes)
    }.joinToString("\n"))) }
    mind.forEach {r -> add(DayThread("mind:${r.id}",r.dateTime.take(10),"Sanctuary","Check-in · ${r.dateTime.drop(11).take(5)}",buildList {
        if(r.feelings.isNotEmpty())add(r.feelings.sorted().joinToString(" · "))
        if(r.detailedRatings)add("Mood ${r.mood}/10 · anxiety ${r.anxiety}/10 · energy ${r.energy}/10")
        if(r.notes.isNotBlank())add(r.notes)
    }.joinToString("\n").ifBlank {"A check-in kept."})) }
    sleeps.forEach {r -> add(DayThread("sleep:${r.id}",r.date,"Sleep","${sleepDurationLabel(r.durationMinutes)} of recorded rest",buildList {
        add("Wake date · ${r.wakeTime.take(10)}")
        if(r.quality.isNotBlank())add(r.quality)
        if(r.dream.isNotBlank())add("Dream · ${r.dream}")
        if(r.wakingEnergy.isNotBlank())add("Waking energy · ${r.wakingEnergy}")
    }.joinToString("\n"),r.journalId)) }
    doses.forEach {r -> add(DayThread("dose:${r.id}",r.dateTime.take(10),"Medication",medications.firstOrNull {it.id==r.medicationId}?.name ?: "Medication record","${r.status} · ${r.dateTime.drop(11).take(5)}${if(r.scheduledFor.isNotBlank()) "\nScheduled for ${r.scheduledFor}" else ""}${if(r.notes.isNotBlank()) "\n${r.notes}" else ""}")) }
    pages.filter {it.section!="Templates"}.forEach {p ->
        add(DayThread("page:${p.id}",p.reflectionDate.ifBlank {p.createdAt.take(10)},"Pages",p.title.ifBlank {"Untitled page"},"${p.section} · ${if(p.reflectionDate.isBlank()) "created this day" else "reflection for this day"}${if(p.notebook.isNotBlank()) " · ${p.notebook}" else ""}",p.id))
        if(p.ritualJson.isNotBlank()) {
            val r=RitualDetails.fromJson(p.ritualJson)
            if(r.plannedDate.isNotBlank())add(DayThread("plan:${p.id}",r.plannedDate,"Rituals","Planned · ${p.title}",r.intention,p.id))
            if(r.completedDate.isNotBlank())add(DayThread("ritual:${p.id}",r.completedDate,"Rituals","Practised · ${p.title}",r.reflection.ifBlank {r.intention},p.id))
        }
    }
    therapy.forEach {r -> add(DayThread("therapy:${r.id}",r.date,"Therapy",r.title,listOf(r.before,r.after).filter {it.isNotBlank()}.joinToString("\n").ifBlank {"A session note kept."},r.journalId)) }
    tarot.forEach {r -> add(DayThread("tarot:${r.id}",r.date,"Tarot",r.title,"${r.spread}\n${r.cards}",r.journalId)) }
}.filter {runCatching {LocalDate.parse(it.date)}.isSuccess}
