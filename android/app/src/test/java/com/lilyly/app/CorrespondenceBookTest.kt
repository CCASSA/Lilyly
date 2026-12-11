package com.lilyly.app

import org.junit.Assert.*
import org.junit.Test

class CorrespondenceBookTest {
    @Test fun startersAreEmptyJournalDraftsWithEditableTopicTags() {
        val draft = correspondenceDraft("Crystals & stones")
        assertEquals(correspondenceBook, draft.section)
        assertEquals("Crystals & stones", draft.tags)
        assertTrue(draft.body.isBlank())
        val edited = draft.copy(title="A note", tags="My own words", body="Personal meaning")
        assertEquals(edited, JournalEntry.fromJson(edited.toJson()))
        assertTrue(correspondenceDraft(null).tags.isBlank())
        assertTrue(correspondenceDraft("My own topic").tags.isBlank())
        assertTrue(correspondenceDraft("Unknown starter").tags.isBlank())
    }
}
