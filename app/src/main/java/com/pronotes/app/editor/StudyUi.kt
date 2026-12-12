package com.pronotes.app.editor

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pronotes.app.data.Flashcard
import com.pronotes.app.data.PageSize
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppDialogSurface
import com.pronotes.app.ui.AppMenuButton
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSheet
import com.pronotes.app.ui.AppSliderRow
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.FanCardSpec
import com.pronotes.app.ui.FannedColorfulCardsDeck
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ScaleInAnimatedText
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.Swatch
import com.pronotes.app.ui.appCardShape

private val Pill = CircleShape

@Composable
fun CardEditorDialog(vm: EditorViewModel, draft: EditorViewModel.CardDraft) {
    var front by remember(draft) { mutableStateOf(draft.card.front) }
    var back by remember(draft) { mutableStateOf(draft.card.back) }
    var hint by remember(draft) { mutableStateOf(draft.card.hint) }
    var starred by remember(draft) { mutableStateOf(draft.card.starred) }
    val hasPicture = !draft.card.frontImage.isNullOrBlank()
    AppDialog(
        onDismissRequest = { vm.cardDraft = null },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (draft.isNew) "New flashcard" else "Edit flashcard", modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Star card",
                    tint = if (starred) ProButtonPalette.VibrantOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(Pill)
                        .clickable { starred = !starred }
                        .padding(6.dp),
                )
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("QUESTION", style = MaterialTheme.typography.labelMedium, color = studyAccent(), letterSpacing = 1.sp)
                CardPicture(vm, draft.card.frontImage, Modifier.fillMaxWidth().heightIn(max = 220.dp))
                OutlinedTextField(
                    front,
                    { front = it },
                    minLines = if (!hasPicture) 2 else 1,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text(if (!hasPicture) "Question or key concept" else "Question (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("ANSWER", style = MaterialTheme.typography.labelMedium, color = studyAccent(), letterSpacing = 1.sp)
                CardPicture(vm, draft.card.backImage, Modifier.fillMaxWidth().heightIn(max = 200.dp))
                OutlinedTextField(
                    back,
                    { back = it },
                    minLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Answer or detailed explanation") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    hint,
                    { hint = it },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text("Memory hint (optional)") },
                    placeholder = { Text("A clue you can reveal during review") },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = { vm.captureBack(draft.copy(card = draft.card.copy(front = front, back = back, hint = hint, starred = starred))) },
                ) { Text("Capture answer from page") }
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.saveCard(draft.card.copy(front = front.trim(), back = back.trim(), hint = hint.trim(), starred = starred)) },
                enabled = (front.isNotBlank() || hasPicture) && (back.isNotBlank() || !draft.card.backImage.isNullOrBlank()),
                shape = Pill,
                colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.ElectricBlue, contentColor = Color.White),
            ) { Text(if (draft.isNew) "Add card" else "Save changes") }
        },
        dismissButton = { TextButton(onClick = { vm.cardDraft = null }) { Text("Cancel") } },
    )
}

private enum class CardFilter(val label: String) {
    ALL("All"), DUE("Due"), STAR("Starred"), MISSED("Missed"), NEW("New"), MASTERED("Mastered"), DRAFT("Incomplete")
}

private val Flashcard.readyForReview: Boolean get() =
    (front.isNotBlank() || !frontImage.isNullOrBlank()) && (back.isNotBlank() || !backImage.isNullOrBlank())

private fun intervalLabel(ms: Long): String = when {
    ms <= 0 -> "Due now"
    ms < 3600000 -> "${(ms + 59999) / 60000} min"
    ms < 86400000 -> "${(ms + 3599999) / 3600000} hr"
    else -> "${(ms + 86399999) / 86400000} d"
}

@Composable
private fun studyAccent(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < .5f) Color(0xFFC8BCFF) else Color(0xFF5039B4)

@Composable
private fun CardPicture(vm: EditorViewModel, file: String?, modifier: Modifier) {
    if (file.isNullOrBlank()) return
    androidx.compose.runtime.key(file) {
        val result by produceState<Pair<Boolean, Bitmap?>>(false to null, vm, file) {
            value = true to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { vm.cardImage(file) }
        }
        val bitmap = result.second
        if (bitmap != null) Image(bitmap.asImageBitmap(), "Notebook clipping", modifier, contentScale = ContentScale.Fit)
        else Text(if (result.first) "Image unavailable" else "Loading image…", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun CardStar(selected: Boolean, toggle: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.12f else 1f,
        tween(if (com.pronotes.app.ui.LocalReduceMotion.current) 0 else 180), label = "Star")
    Icon(if (selected) Icons.Filled.Star else Icons.Outlined.StarBorder,
        if (selected) "Unstar card" else "Star card",
        Modifier.size(44.dp).clip(Pill).clickable(onClick = toggle).padding(11.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale },
        tint = if (selected) Color(0xFFE5A121) else MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StudyPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(scheme.surface)
        .background(Brush.linearGradient(listOf(studyAccent().copy(alpha = .10f), Color.Transparent,
            Color(0x1872C6EF))))
        .border(1.dp, studyAccent().copy(alpha = .16f), shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun FlashcardsDialog(vm: EditorViewModel, onClose: () -> Unit) {
    var session by remember { mutableStateOf<List<String>?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CardFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<Flashcard?>(null) }
    var quiz by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < .5f
    val cards = vm.cards
    val now by produceState(System.currentTimeMillis(), cards, session) {
        while (true) {
            value = System.currentTimeMillis()
            kotlinx.coroutines.delay(15000)
        }
    }
    val shown = remember(cards, query, filter, now) {
        val term = query.trim()
        cards.filter { c ->
            (term.isEmpty() || c.front.contains(term, true) || c.back.contains(term, true) || c.hint.contains(term, true)) &&
                when (filter) {
                    CardFilter.ALL -> true
                    CardFilter.DUE -> c.readyForReview && c.due <= now
                    CardFilter.STAR -> c.starred
                    CardFilter.MISSED -> c.lapses > 0 && c.box == 0
                    CardFilter.NEW -> c.reviews == 0
                    CardFilter.MASTERED -> c.box >= 4
                    CardFilter.DRAFT -> !c.readyForReview
                }
        }.sortedWith(compareBy<Flashcard> { it.reviews == 0 }.thenBy { it.due })
    }
    val ready = remember(shown) { shown.filter { it.readyForReview } }
    val due = remember(ready, now) { ready.filter { it.due <= now } }
    fun back() { if (session != null) session = null else onClose() }
    Dialog(onDismissRequest = { back() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        com.pronotes.app.ui.ForceHighRefreshDialogWindow()
        Box(Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(8.dp), contentAlignment = Alignment.Center) {
            AppDialogSurface(modifier = Modifier.widthIn(max = 760.dp).heightIn(max = 860.dp).fillMaxSize()) {
                Column(Modifier.fillMaxSize().background(if (dark) scheme.surface else Color.White)
                    .background(Brush.verticalGradient(listOf(studyAccent().copy(alpha = .09f), Color.Transparent), endY = 480f))
                    .padding(horizontal = 16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (session == null) "Flashcards" else if (quiz) "Quick quiz" else "Recall",
                                style = com.pronotes.app.ui.ProFontVoice.sectionEditorial().copy(fontSize = 24.sp))
                            Text(vm.title, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (session == null) {
                            Button(onClick = { vm.newTextCard() }, colors = ButtonDefaults.buttonColors(
                                containerColor = studyAccent(), contentColor = if (dark) Color.Black else Color.White)) {
                                Text("+ Card")
                            }
                            Icon(Icons.Rounded.Close, "Close", Modifier.size(44.dp).clip(Pill).clickable(onClick = onClose).padding(10.dp))
                        } else TextButton(onClick = { back() }) { Text("End review") }
                    }
                    val ids = session
                    if (ids != null) {
                        StudyView(vm, ids, quiz, onDone = { session = null })
                    } else {
                        val list = androidx.compose.foundation.lazy.rememberLazyListState()
                        androidx.compose.runtime.LaunchedEffect(filter, query) { list.scrollToItem(0) }
                        LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 22.dp)) {
                            item("overview") {
                                StudyPanel {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(if (cards.isEmpty()) "Create your first card" else if (shown.isEmpty()) "No matches"
                                                else if (ready.isEmpty()) "Finish your cards" else if (due.isEmpty()) "Caught up"
                                                else "${due.size} due now", style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold)
                                            Text(when {
                                                cards.isEmpty() -> "Write a question, capture a diagram or extract pairs from notes."
                                                shown.isEmpty() -> "Try another filter or search."
                                                ready.isEmpty() -> "Add the missing side before reviewing."
                                                due.isEmpty() -> "Next review in ${intervalLabel(ready.minOf { it.due } - now)}"
                                                else -> "${due.count { it.reviews > 0 }} reviews  ·  ${due.count { it.reviews == 0 }} new"
                                            }, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                        }
                                        Canvas(Modifier.size(68.dp)) {
                                            val w = size.width
                                            listOf(-14f, 0f, 13f).forEachIndexed { i, angle ->
                                                rotate(angle, androidx.compose.ui.geometry.Offset(w * .5f, w * .85f)) {
                                                    drawRoundRect(listOf(Color(0xFF91C5FF), Color(0xFFA997FF), Color(0xFF5945BE))[i],
                                                        androidx.compose.ui.geometry.Offset(w * .23f, w * .13f),
                                                        androidx.compose.ui.geometry.Size(w * .54f, w * .72f),
                                                        androidx.compose.ui.geometry.CornerRadius(w * .085f))
                                                    if (i == 2) repeat(3) { j ->
                                                        val y = w * (.32f + j * .105f)
                                                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(w * .34f, y),
                                                            androidx.compose.ui.geometry.Offset(w * (if (j == 2) .54f else .66f), y), w * .035f)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (ready.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { quiz = false; session = due.ifEmpty { ready }.map { it.id } },
                                                modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = studyAccent(),
                                                    contentColor = if (dark) Color.Black else Color.White)) {
                                                Text(if (due.isEmpty()) "Review all" else "Review due")
                                            }
                                            OutlinedButton(onClick = { quiz = true; session = ready.map { it.id }.shuffled() },
                                                modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) { Text("Quiz me") }
                                        }
                                        if (due.isNotEmpty() && due.size < ready.size) {
                                            TextButton(onClick = { quiz = false; session = ready.map { it.id } }) {
                                                Text("Review all ${ready.size} matching cards")
                                            }
                                        }
                                    }
                                }
                            }
                            item("tools") {
                                Row(Modifier.horizontalScroll(rememberScrollState())) {
                                    TextButton(onClick = { onClose(); vm.capturingFront = true; vm.capturingCard = true }) { Text("Capture question") }
                                    TextButton(onClick = { vm.autoGenerateFlashcards(); filter = CardFilter.ALL; query = "" }) { Text("From notes") }
                                    if (cards.isNotEmpty()) TextButton(onClick = {
                                        val send = Intent(Intent.ACTION_SEND).setType("text/csv")
                                            .putExtra(Intent.EXTRA_SUBJECT, vm.title + " flashcards")
                                            .putExtra(Intent.EXTRA_TEXT, vm.cardsCsv())
                                        context.startActivity(Intent.createChooser(send, "Export flashcards"))
                                    }) { Text("Export CSV") }
                                }
                            }
                            if (cards.isEmpty()) item("guide") {
                                Text("For automatic cards, write one term and definition per line, separated by a colon. Titled sticky notes work too.",
                                    color = scheme.onSurfaceVariant)
                            } else {
                                item("search") {
                                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                                        placeholder = { Text("Search questions, answers or hints") },
                                        shape = RoundedCornerShape(18.dp), trailingIcon = {
                                            if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") }
                                        })
                                }
                                item("filters") {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CardFilter.entries.forEach { option ->
                                            AppChip(selected = filter == option, onClick = { filter = option },
                                                label = option.label, tint = studyAccent())
                                        }
                                    }
                                }
                                item("count") { Text("${shown.size} of ${cards.size} cards", style = MaterialTheme.typography.labelMedium) }
                                items(shown, key = { it.id }) { c ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                        .background(scheme.onSurface.copy(alpha = .045f))
                                        .clickable { vm.cardDraft = EditorViewModel.CardDraft(c, false) }.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(c.front.ifBlank { "Image question" }, fontWeight = FontWeight.SemiBold,
                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            if (c.front.isBlank()) CardPicture(vm, c.frontImage, Modifier.height(68.dp))
                                            Text(when {
                                                !c.readyForReview -> "Incomplete · tap to edit"
                                                c.reviews == 0 -> "New"
                                                c.due <= now -> "Due now"
                                                else -> "In ${intervalLabel(c.due - now)}"
                                            } + "  ·  ${c.reviews} reviews", color = studyAccent(), style = MaterialTheme.typography.labelMedium)
                                        }
                                        CardStar(c.starred) { vm.toggleStarCard(c.id) }
                                        AppMenuButton(contentPadding = PaddingValues(0.dp), contentDescription = "Card options",
                                            items = buildList {
                                                add(AppMenuItem(label = "Edit") { vm.cardDraft = EditorViewModel.CardDraft(c, false) })
                                                if (c.pageId != null) add(AppMenuItem(label = "Show in notebook") { onClose(); vm.showCardSource(c) })
                                                add(AppMenuItem(label = "Delete", destructive = true) { pendingDelete = c })
                                            }) { Icon(Icons.Outlined.MoreHoriz, "Options", Modifier.padding(8.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        pendingDelete?.let { c ->
            AppDialog(onDismissRequest = { pendingDelete = null }, title = { Text("Delete card?") },
                text = { Text("This also removes its review history.") },
                confirmButton = { TextButton(onClick = { vm.deleteCard(c.id); pendingDelete = null }) { Text("Delete", color = scheme.error) } },
                dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } })
        }
    }
}

@Composable
private fun StudyView(vm: EditorViewModel, ids: List<String>, quiz: Boolean, onDone: () -> Unit) {
    var queue by remember { mutableStateOf(ids) }
    var index by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(0) }
    val missed = remember { mutableStateListOf<String>() }
    val scheme = MaterialTheme.colorScheme
    val reduce = com.pronotes.app.ui.LocalReduceMotion.current
    val progress by animateFloatAsState(index.toFloat() / queue.size.coerceAtLeast(1),
        tween(if (reduce) 0 else 280), label = "Review progress")
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(Pill),
        color = studyAccent())
    val id = queue.getOrNull(index)
    val card = vm.cards.firstOrNull { it.id == id }
    if (card == null) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 20.dp)) {
            StudyPanel {
                Text("Round complete", style = com.pronotes.app.ui.ProFontVoice.sectionEditorial())
                Text("${index - missed.size} of $index recalled", style = MaterialTheme.typography.headlineMedium)
                Text(if (missed.isEmpty()) "All caught up for this round." else "${missed.size} to revisit. Try them again now or return in 10 minutes.")
                if (missed.isNotEmpty()) Button(onClick = {
                    queue = missed.toList()
                    missed.clear()
                    index = 0
                    round++
                }, modifier = Modifier.fillMaxWidth()) { Text("Retry missed cards") }
                OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Back to deck") }
            }
        }
        return
    }
    val alternatives = remember(ids) {
        vm.cards.filter { it.readyForReview && it.backImage == null && it.back.isNotBlank() }
            .map { it.back.trim() }.distinctBy { it.lowercase() }
    }
    androidx.compose.runtime.key(round, card.id) {
        var revealed by remember { mutableStateOf(false) }
        var hint by remember { mutableStateOf(false) }
        var sourceOpen by remember { mutableStateOf(false) }
        var answer by remember { mutableStateOf<String?>(null) }
        val correct = card.back.trim()
        val choices = remember {
            if (!quiz || correct.isEmpty() || card.backImage != null) emptyList()
            else (alternatives.filterNot { it.equals(correct, true) }.shuffled().take(3) + correct).shuffled()
        }
        val multiple = choices.size >= 2
        val position = index
        fun grade(value: Int) {
            if (!revealed || index != position || queue.getOrNull(index) != card.id) return
            vm.gradeCard(card.id, value)
            if (value == 0) missed.add(card.id)
            index++
        }
        val focus = remember { FocusRequester() }
        val scroll = rememberScrollState()
        androidx.compose.runtime.LaunchedEffect(Unit) { focus.requestFocus() }
        androidx.compose.runtime.LaunchedEffect(revealed) { scroll.scrollTo(0) }
        val enter = remember { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0f) }
        androidx.compose.runtime.LaunchedEffect(reduce) { enter.animateTo(1f, tween(if (reduce) 0 else 240)) }
        Column(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || event.nativeKeyEvent.repeatCount > 0) false
            else when (event.key) {
                Key.Escape -> { onDone(); true }
                Key.Spacebar -> if (!multiple && !revealed) { revealed = true; true } else false
                else -> {
                    val n = when (event.key) {
                        Key.One, Key.NumPad1 -> 0
                        Key.Two, Key.NumPad2 -> 1
                        Key.Three, Key.NumPad3 -> 2
                        Key.Four, Key.NumPad4 -> 3
                        else -> -1
                    }
                    when {
                        multiple && !revealed && n in choices.indices -> { answer = choices[n]; revealed = true; true }
                        !multiple && revealed && n >= 0 -> { grade(n); true }
                        else -> false
                    }
                }
            }
        }.focusRequester(focus).focusable().verticalScroll(scroll).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Card ${index + 1} of ${queue.size}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (queue.size - index > 2) Icon(Icons.Outlined.Shuffle, "Shuffle remaining cards",
                    Modifier.size(44.dp).clip(Pill).clickable {
                        queue = queue.take(index + 1) + queue.drop(index + 1).shuffled()
                    }.padding(11.dp))
                CardStar(card.starred) { vm.toggleStarCard(card.id) }
            }
            StudyPanel(Modifier.graphicsLayer {
                alpha = enter.value
                translationY = (1f - enter.value) * 14.dp.toPx()
            }.then(if (!multiple && !revealed) Modifier.clickable { revealed = true } else Modifier)) {
                Text(if (quiz && !multiple) "SELF REVIEW" else "QUESTION",
                    style = MaterialTheme.typography.labelMedium, color = studyAccent(), letterSpacing = 1.2.sp)
                if (card.front.isNotBlank()) Text(card.front, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold)
                CardPicture(vm, card.frontImage, Modifier.fillMaxWidth().heightIn(max = 280.dp))
                if (card.hint.isNotBlank() && !revealed) {
                    if (hint) Text(card.hint, color = studyAccent())
                    else TextButton(onClick = { hint = true }) { Text("Show hint") }
                }
                if (revealed) {
                    val reveal = remember { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0f) }
                    androidx.compose.runtime.LaunchedEffect(Unit) { reveal.animateTo(1f, tween(if (reduce) 0 else 260)) }
                    Column(Modifier.fillMaxWidth().graphicsLayer {
                        alpha = reveal.value
                        rotationX = -18f * (1f - reveal.value)
                        cameraDistance = 14f * density
                    }.clip(RoundedCornerShape(16.dp)).background(studyAccent().copy(alpha = .08f)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (!multiple) "ANSWER" else if (answer == correct) "CORRECT" else "CORRECT ANSWER",
                            style = MaterialTheme.typography.labelMedium, color = studyAccent())
                        if (correct.isNotEmpty()) Text(correct, style = MaterialTheme.typography.titleLarge)
                        CardPicture(vm, card.backImage, Modifier.fillMaxWidth().heightIn(max = 320.dp))
                        if (multiple && answer != correct) Text("Your answer: $answer", color = scheme.error)
                    }
                }
            }
            when {
                multiple && !revealed -> choices.forEachIndexed { i, option ->
                    OutlinedButton(onClick = { if (!revealed) { answer = option; revealed = true } },
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("${i + 1}.  $option", Modifier.fillMaxWidth())
                    }
                }
                !revealed -> Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) { Text("Reveal answer") }
                multiple -> Button(onClick = { grade(if (answer == correct) 2 else 0) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (answer == correct) "Next · Good" else "Next · Again")
                }
                else -> {
                    Text("When should this card return?", style = MaterialTheme.typography.titleSmall)
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth < 420.dp) 2 else 4
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (0..3).chunked(columns).forEach { grades ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    grades.forEach { g ->
                                        val tint = listOf(Color(0xFFE45369), Color(0xFFE6A13C), Color(0xFF7262EA), Color(0xFF26B598))[g]
                                        val next = com.pronotes.app.data.StudyStore.review(card, g, 0L).due
                                        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                            .background(tint.copy(alpha = .15f)).clickable { grade(g) }.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(listOf("Again", "Hard", "Good", "Easy")[g], fontWeight = FontWeight.Bold)
                                            Text(intervalLabel(next), style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val page = vm.pages.indexOfFirst { it.id == card.pageId }
            if (page >= 0) {
                TextButton(onClick = { sourceOpen = !sourceOpen }) {
                    Text(if (sourceOpen) "Hide source" else "View source · page ${page + 1}")
                }
                if (sourceOpen) {
                    val image by produceState<Pair<Boolean, Bitmap?>>(false to null, page) {
                        value = true to vm.thumbnail(page, 880)
                    }
                    val bmp = image.second
                    if (bmp != null) Image(bmp.asImageBitmap(), "Source page", Modifier.fillMaxWidth())
                    else Text(if (image.first) "Source unavailable" else "Loading page…")
                }
            }
        }
    }
}

@Composable
fun LinkSheet(vm: EditorViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var url by remember { mutableStateOf("") }
    Dialog(onDismissRequest = { vm.linkSheet = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        com.pronotes.app.ui.ForceHighRefreshDialogWindow()
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.linkSheet = null }
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AppDialogSurface(
                shape = appCardShape(4f),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("Add link", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Tap linked content with a finger to follow it. Long-press its blue badge to remove.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    AppSegmentedControl(
                        options = listOf("Page", "Website"),
                        selectedIndex = tab,
                        onSelect = { tab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    if (tab == 0) {
                        LazyVerticalGrid(
                            GridCells.Adaptive(96.dp),
                            Modifier.weight(1f, fill = false),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(vm.pages.size, key = { vm.pages[it].id }) { i ->
                                val thumb by produceState<android.graphics.Bitmap?>(null, i) { value = vm.thumbnail(i, 200) }
                                val current = i == vm.pageIndex
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { vm.linkToPage(i) }
                                        .padding(2.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 120.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (current) ProButtonPalette.ElectricBlue.copy(alpha = 0.20f)
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                            ),
                                    ) {
                                        thumb?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth()) }
                                    }
                                    Text(
                                        "Page ${i + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (current) ProButtonPalette.ElectricBlue else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            url,
                            { url = it },
                            singleLine = true,
                            shape = Pill,
                            placeholder = { Text("example.com") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { vm.linkToUrl(url) },
                            enabled = url.trim().contains('.'),
                            shape = Pill,
                            colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.ElectricBlue, contentColor = Color.White),
                        ) { Text("Add link") }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { vm.linkSheet = null }, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplateSheet(vm: EditorViewModel, onClose: () -> Unit) {
    val cur = vm.currentPage
    var pickedStyle by remember { mutableStateOf(cur?.paper ?: PaperStyle.RULED) }
    var lineScale by remember { mutableFloatStateOf(cur?.lineScale ?: 1f) }
    var lineColor by remember { mutableStateOf(cur?.lineColor) }
    var paperColor by remember { mutableStateOf(cur?.paperColor) }
    var target by remember { mutableIntStateOf(0) }
    val groups = remember { listOf("Writing", "Grids", "Planning", "Study", "Music") }
    var activeGroup by remember { mutableStateOf(pickedStyle.group) }
    val byGroup = remember { PaperStyle.pickerEntries.groupBy { it.group } }
    val previewRenderer = remember { vm.renderer() }

    var templateRevealed by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { templateRevealed = true }
    val templateIconLift by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (templateRevealed) 0.dp else 44.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ),
        label = "templateIconLift",
    )
    val templateIconScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (templateRevealed) 1f else 0.70f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ),
        label = "templateIconScale",
    )

    AppSheet(onDismissRequest = {
        templateRevealed = false
        onClose()
    }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = templateIconLift.toPx()
                            scaleX = templateIconScale
                            scaleY = templateIconScale
                        }
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(Color(0xFFFF7A18), Color(0xFFFF3E8E)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    com.pronotes.app.ui.ProIconView(
                        com.pronotes.app.ui.ProIcon.TEMPLATE,
                        Color.White,
                        Modifier.size(22.dp),
                    )
                }
                ScaleInAnimatedText(
                    text = "Page Templates",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                groups.forEach { g ->
                    AppChip(
                        selected = activeGroup == g,
                        onClick = { activeGroup = g },
                        label = g,
                        tint = ProButtonPalette.ElectricBlue,
                    )
                }
            }
            val styles = byGroup[activeGroup].orEmpty()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                styles.forEach { style ->
                    val selected = style == pickedStyle
                    AppCard(
                        onClick = { pickedStyle = style },
                        containerColor = if (selected) ProButtonPalette.ElectricBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier
                            .width(104.dp)
                            .border(
                                width = if (selected) 2.dp else 0.dp,
                                color = if (selected) ProButtonPalette.ElectricBlue else Color.Transparent,
                                shape = appCardShape(),
                            ),
                    ) {
                        val previewPage = remember(style, lineScale, lineColor, paperColor) {
                            Page(
                                id = "preview-${style.name}",
                                width = PageSize.WIDTH,
                                height = PageSize.HEIGHT,
                                paper = style,
                                paperColor = paperColor,
                                lineScale = lineScale,
                                lineColor = lineColor,
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(paperColor ?: 0xFFFFFFFF.toInt())),
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val sx = size.width / previewPage.width
                                val sy = size.height / previewPage.height
                                drawIntoCanvas { c ->
                                    c.nativeCanvas.save()
                                    c.nativeCanvas.scale(sx, sy)
                                    previewRenderer.drawPaper(c.nativeCanvas, previewPage, null, false)
                                    c.nativeCanvas.restore()
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            style.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                }
            }

            AppSliderRow(
                title = "LINE SPACING",
                valueText = "%.0f%%".format(lineScale * 100f),
                value = lineScale,
                valueRange = 0.6f..1.6f,
                onValueChange = { lineScale = it },
            )

            Text("LINE COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.horizontalScroll(rememberScrollState())) {
                AppChip(selected = lineColor == null, onClick = { lineColor = null }, label = "Auto")
                Spacer(Modifier.width(6.dp))
                listOf(0xFFD5DEEA, 0xFFB0BEC5, 0xFF93C5FD, 0xFFA7F3D0, 0xFFFCA5A5, 0xFF475569).forEach { c ->
                    val ci = c.toInt()
                    Swatch(ci, lineColor == ci, 20) { lineColor = ci }
                }
            }

            Text("PAPER TINT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.horizontalScroll(rememberScrollState())) {
                AppChip(selected = paperColor == null, onClick = { paperColor = null }, label = "Default")
                Spacer(Modifier.width(6.dp))
                listOf(0xFFFFFFFF, 0xFFFBF7EC, 0xFFF5F4E6, 0xFFF1F2F4, 0xFFEAF4FF, 0xFF22252B).forEach { c ->
                    val ci = c.toInt()
                    Swatch(ci, paperColor == ci, 20) { paperColor = ci }
                }
            }

            AppSegmentedControl(
                options = listOf("This page", "New page", "All pages"),
                selectedIndex = target,
                onSelect = { target = it },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                TextButton(onClick = onClose) { Text("Cancel") }
                Button(
                    onClick = {
                        vm.applyTemplate(pickedStyle, lineScale, lineColor, paperColor, target)
                        onClose()
                    },
                    shape = Pill,
                    colors = ButtonDefaults.buttonColors(containerColor = ProButtonPalette.ElectricBlue, contentColor = Color.White),
                ) {
                    Text("Apply template")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TapePatternPicker(vm: EditorViewModel, onPickImage: () -> Unit) {
    val context = LocalContext.current
    val customTapes = vm.customTapes
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            TapePatterns.names.forEach { name ->
                val selected = vm.tapePattern == name
                val tileBmp by produceState<Bitmap?>(null, name, vm.tapeColor) {
                    value = TapePatterns.tile(name, vm.tapeColor)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(58.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) ProButtonPalette.ElectricBlue else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { vm.tapePattern = name }
                        .padding(4.dp),
                ) {
                    tileBmp?.let { bmp ->
                        Image(
                            bmp.asImageBitmap(),
                            contentDescription = TapePatterns.label(name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        TapePatterns.label(name),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            AppChip(
                selected = false,
                onClick = onPickImage,
                label = "Import tape",
                leadingIcon = { Icon(Icons.Outlined.Add, null, Modifier.size(15.dp)) },
                tint = ProButtonPalette.SkyCyan,
            )
        }
        if (customTapes.isNotEmpty()) {
            Text(
                "SAVED CUSTOM TAPES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customTapes.forEach { fileName ->
                    val pat = "apptape:$fileName"
                    val selected = vm.tapePattern == pat
                    val thumb by produceState<Bitmap?>(null, fileName) {
                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.pronotes.app.data.CustomTapeStore.loadBitmap(context, fileName, maxDim = 256)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(66.dp)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ProButtonPalette.ElectricBlue else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { vm.tapePattern = pat },
                    ) {
                        thumb?.let { bmp ->
                            Image(
                                bmp.asImageBitmap(),
                                contentDescription = "Custom tape",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .clickable { vm.deleteCustomTape(fileName) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove custom tape",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
