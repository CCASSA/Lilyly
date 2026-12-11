package com.lilyly.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingHistoryScreen(store:AppStore,onBack:()->Unit,onBook:(String,Int)->Unit) {
    BackHandler(onBack=onBack)
    var removing by remember {mutableStateOf<Pair<String,String>?>(null)}
    var window by rememberSaveable { mutableStateOf(ReadingWindow.ALL.name) }
    var filterId by rememberSaveable { mutableStateOf("") }
    var byDay by rememberSaveable { mutableStateOf(false) }
    var showingBooks by remember { mutableStateOf(false) }
    val selectedBook = store.books.firstOrNull { it.id == filterId }
    val selectedWindow = ReadingWindow.valueOf(window)
    val filtered = selectedBook != null || selectedWindow != ReadingWindow.ALL
    val rows = readingHistoryRows(store.books, LocalDate.now(), selectedWindow, selectedBook?.id)
    val days = if (byDay) readingDays(rows) else emptyList()
    val earlier=store.books.sumOf {(it.readingSeconds-it.sessions.sumOf {row->row.seconds}).coerceAtLeast(0)}
    Scaffold(topBar={TopAppBar(title={Text("Hours among the pages")},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back to shelves")}})}) {padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("reading-history"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            item {
                Text(readingDuration(if (filtered) rows.sumOf { it.session.seconds } else store.books.sumOf { it.readingSeconds }),
                    style=MaterialTheme.typography.displaySmall)
                Text(if (filtered) "Time in selected sessions" else "Time among your saved books",style=MaterialTheme.typography.titleMedium)
                Text("Sessions record time with the reader open in the foreground, including its tools. They pause when you leave or put Lilyly in the background; they do not measure attention or reading speed.",style=MaterialTheme.typography.bodySmall)
                if(earlier>0) Text("${readingDuration(earlier)} from earlier versions has no dated session history.",style=MaterialTheme.typography.bodySmall)
            }
            item {
                Text("Reading history", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!byDay, { byDay = false }, label = { Text("Sessions") })
                    FilterChip(byDay, { byDay = true }, label = { Text("By day") })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReadingWindow.entries.forEach { period ->
                        FilterChip(selectedWindow == period, { window = period.name }, label = { Text(period.label) })
                    }
                }
                if (store.books.size > 1 || selectedBook != null) Box {
                    TextButton(onClick = { showingBooks = true }) { Text(selectedBook?.let { "Book: ${it.title}" } ?: "All books") }
                    DropdownMenu(expanded = showingBooks, onDismissRequest = { showingBooks = false }) {
                        DropdownMenuItem(text = { Text("All books") }, onClick = { filterId = ""; showingBooks = false })
                        store.books.sortedBy { it.title.lowercase() }.forEach { book ->
                            DropdownMenuItem(text = { Text(book.title) }, onClick = { filterId = book.id; showingBooks = false })
                        }
                    }
                }
                if (filtered) {
                    Text("${rows.size} recorded ${if (rows.size == 1) "session" else "sessions"} in this view", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { window = ReadingWindow.ALL.name; filterId = "" }) { Text("Clear filters") }
                }
            }
            if(rows.isEmpty()) item {
                if (filtered) Text("No sessions match these filters.",style=MaterialTheme.typography.titleMedium)
                else {Text("Your next chapter starts here",style=MaterialTheme.typography.headlineSmall);Text("Open a book and spend a little time with it. Your session will appear after you leave the reader.")}
            }
            if (byDay && days.isNotEmpty()) {
                item {
                    Text("${days.size} ${if (days.size == 1) "day" else "days"} with recorded reading",
                        style = MaterialTheme.typography.titleMedium)
                    Text("Each session counts toward its local start date, even if it crosses midnight. Undated time from older versions is not included here.",
                        style = MaterialTheme.typography.bodySmall)
                }
                items(days, key = { "reading-day-${it.date}" }) { day ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotanicalDivider()
                        Text(day.date.format(DateTimeFormatter.ofPattern("d MMM yyyy")), style = MaterialTheme.typography.headlineSmall)
                        Text(readingDuration(day.seconds), style = MaterialTheme.typography.titleLarge)
                        Text("${day.sessionCount} ${if (day.sessionCount == 1) "session" else "sessions"} · ${day.bookCount} ${if (day.bookCount == 1) "book" else "books"}")
                    }
                }
            }
            if (!byDay) items(rows,key={"${it.book.id}-${it.session.id}"}) {(book,session,started) ->
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    BotanicalDivider()
                    Text(book.title,style=MaterialTheme.typography.headlineSmall)
                    Text(started.format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm XXX")),style=MaterialTheme.typography.labelLarge)
                    Text(readingDuration(session.seconds),style=MaterialTheme.typography.titleLarge)
                    Text("${if(book.format=="PDF") "Pages" else "Sections"} ${session.firstPosition+1} → ${session.lastPosition+1}")
                    TextButton(onClick={onBook(book.id,session.lastPosition)}) {Text("Return to this place")}
                    TextButton(onClick={removing=book.id to session.id}) {Text("Remove session") }
                }
            }
        }
    }
    removing?.let {target ->
        AlertDialog(onDismissRequest={removing=null},title={Text("Remove this session?")},
            text={Text("This removes the session and its time from your reading total. Your book, saved place, bookmarks, notes and journal pages stay. This cannot be undone.")},
            confirmButton={TextButton(onClick={
                store.books.firstOrNull {it.id==target.first}?.let {store.saveBook(removeReadingSession(it,target.second))}
                removing=null
            }) {Text("Remove recorded time")}},
            dismissButton={TextButton(onClick={removing=null}) {Text("Keep session")}})
    }
}
