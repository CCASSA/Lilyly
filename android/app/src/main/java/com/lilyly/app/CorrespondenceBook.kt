package com.lilyly.app

internal const val correspondenceBook = "Personal correspondences"

internal val correspondenceTopics = listOf(
    "Plants & herbs", "Crystals & stones", "Candles & colours", "Moon & planets",
    "Elements", "Seasons", "Symbols & sigils", "My own topic"
)

internal fun correspondenceDraft(topic: String?) = JournalEntry(
    section = correspondenceBook, title = "",
    tags = topic?.takeIf { it in correspondenceTopics && it != "My own topic" }.orEmpty(),
    paper = "Botanical"
)
