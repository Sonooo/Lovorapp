package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LovoraRepository
import com.example.data.local.CoupleStateEntity
import com.example.data.local.DailyAnswerEntity
import com.example.data.local.InboxReplyEntity
import com.example.data.local.InboxThreadEntity
import com.example.data.local.QuestionDeckEntity
import com.example.data.local.QuestionEntity
import com.example.ui.components.LovoraCard

@Composable
fun QuestionsInboxScreen(
    couple: CoupleStateEntity,
    decks: List<QuestionDeckEntity>,
    dailyAnswers: List<DailyAnswerEntity>,
    inboxThreads: List<InboxThreadEntity>,
    inboxReplies: List<InboxReplyEntity>,
    selectedDeckQuestions: List<QuestionEntity>,
    onLoadDeckQuestions: (String) -> Unit,
    onUnlockPremium: () -> Unit,
    onSubmitAnswer: (String, QuestionEntity, String, String, String) -> Unit,
    onSendReply: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var segment by remember { mutableIntStateOf(0) } // 0 = Questions, 1 = Inbox
    var activeDeck by remember { mutableStateOf<QuestionDeckEntity?>(null) }
    var activeThreadId by remember { mutableStateOf<String?>(null) }
    var showUnlockConfirm by remember { mutableStateOf(false) }

    val todayKey = LovoraRepository.epochDayToDateKey(LovoraRepository.currentEpochDay())
    val todayAnswer = dailyAnswers.firstOrNull { it.dateKey == todayKey } ?: dailyAnswers.firstOrNull()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Questions & Inbox",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Answer blindly together — reveal only when both reply",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = segment == 0,
                        onClick = { segment = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("tab_questions_segment")
                    ) { Text("Daily & Decks") }
                    SegmentedButton(
                        selected = segment == 1,
                        onClick = { segment = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("tab_inbox_segment")
                    ) { Text("Inbox (${inboxThreads.size})") }
                }
            }

            if (segment == 0) {
                // Daily Question Card
                if (todayAnswer != null) {
                    item {
                        DailyQuestionCard(
                            answer = todayAnswer,
                            partnerName = couple.partnerName,
                            onSubmit = { text ->
                                val q = QuestionEntity(
                                    id = todayAnswer.questionId,
                                    deckId = todayAnswer.deckId,
                                    prompt = todayAnswer.prompt,
                                    format = todayAnswer.format,
                                    optionA = todayAnswer.optionA,
                                    optionB = todayAnswer.optionB
                                )
                                onSubmitAnswer(todayAnswer.id, q, todayAnswer.deckTitle, text, todayAnswer.dateKey)
                            }
                        )
                    }
                }

                item {
                    Text(
                        text = "Question Decks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(decks, key = { it.id }) { deck ->
                    val isLocked = deck.isPremium && !couple.isPremium
                    LovoraCard(
                        onClick = {
                            if (isLocked) {
                                showUnlockConfirm = true
                            } else {
                                onLoadDeckQuestions(deck.id)
                                activeDeck = deck
                            }
                        },
                        containerColor = if (isLocked) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        } else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.testTag("deck_card_${deck.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isLocked) MaterialTheme.colorScheme.tertiaryContainer
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isLocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = deck.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (deck.isPremium) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = if (isLocked) "20 gems" else "10 Qs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (deck.isPremium) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = deck.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // Private Inbox Threads
                if (inboxThreads.isEmpty()) {
                    item {
                        LovoraCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.MailOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Your Private Inbox is quiet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Revealed daily questions and 'Thinking of you' touches land right here for sweet threaded replies.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(inboxThreads, key = { it.id }) { thread ->
                        val count = inboxReplies.count { it.threadId == thread.id }
                        LovoraCard(
                            onClick = { activeThreadId = thread.id },
                            modifier = Modifier.testTag("inbox_thread_${thread.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (thread.type == "THINKING_OF_YOU") {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = if (thread.type == "THINKING_OF_YOU") "Thinking of you" else thread.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "$count replies",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = thread.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (thread.myAnswer.isNotBlank() || thread.partnerAnswer.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (thread.myAnswer.isNotBlank()) {
                                        Text(
                                            text = "You: ${thread.myAnswer}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (thread.partnerAnswer.isNotBlank()) {
                                        Text(
                                            text = "${couple.partnerName}: ${thread.partnerAnswer}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Active Deck Question Dialog
    val deck = activeDeck
    if (deck != null && selectedDeckQuestions.isNotEmpty()) {
        DeckPlayDialog(
            deck = deck,
            questions = selectedDeckQuestions,
            dailyAnswers = dailyAnswers,
            partnerName = couple.partnerName,
            onDismiss = { activeDeck = null },
            onSubmit = { q, text ->
                onSubmitAnswer("deck_${q.id}", q, deck.title, text, todayKey)
            }
        )
    }

    // Active Thread Reply Dialog (always live from inboxThreads flow)
    val thread = activeThreadId?.let { id -> inboxThreads.firstOrNull { it.id == id } }
    if (thread != null) {
        ThreadDetailDialog(
            thread = thread,
            replies = inboxReplies.filter { it.threadId == thread.id },
            myDeviceId = couple.myDeviceId,
            partnerName = couple.partnerName,
            onDismiss = { activeThreadId = null },
            onSendReply = { body -> onSendReply(thread.id, body) }
        )
    }

    if (showUnlockConfirm) {
        val canAfford = couple.gemBalance >= 20
        AlertDialog(
            onDismissRequest = { showUnlockConfirm = false },
            title = { Text("Unlock Plus Decks?") },
            text = {
                Text(
                    if (canAfford) {
                        "Spend 20 gems to unlock Would You Rather & Deep Questions permanently for both partners? (Balance: ${couple.gemBalance} gems)"
                    } else {
                        "You need 20 gems to unlock Plus decks. Answer daily questions together to earn +10 gems (Balance: ${couple.gemBalance} gems)."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnlockConfirm = false
                        onUnlockPremium()
                    },
                    enabled = canAfford,
                    modifier = Modifier.testTag("confirm_unlock_plus_button")
                ) { Text("Unlock (20 gems)") }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DailyQuestionCard(
    answer: DailyAnswerEntity,
    partnerName: String,
    onSubmit: (String) -> Unit
) {
    var draft by remember(answer.id) { mutableStateOf("") }

    LovoraCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = "TODAY · ${answer.deckTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = if (answer.isRevealed) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = answer.prompt,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(14.dp))

        if (answer.myAnswer.isBlank()) {
            if (answer.format == "THIS_OR_THAT" || answer.format == "GUESS_WHO") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onSubmit(answer.optionA.ifBlank { "Option A" }) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_option_a")
                    ) { Text(answer.optionA.ifBlank { "Option A" }) }
                    FilledTonalButton(
                        onClick = { onSubmit(answer.optionB.ifBlank { "Option B" }) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_option_b")
                    ) { Text(answer.optionB.ifBlank { "Option B" }) }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Write your honest answer…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (draft.isNotBlank()) {
                                    onSubmit(draft)
                                    draft = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_answer_input")
                    )
                    Button(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSubmit(draft)
                                draft = ""
                            }
                        },
                        modifier = Modifier.testTag("daily_answer_submit")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Submit answer")
                    }
                }
            }
        } else {
            // Blind Reveal Panels
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Your answer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(answer.myAnswer, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (answer.isRevealed) "$partnerName's answer (Revealed!)" else "$partnerName's answer (Locked)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (answer.isRevealed) {
                        Text(
                            text = answer.partnerAnswer,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Locked answer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Secret until your partner replies",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        Modifier.blur(3.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckPlayDialog(
    deck: QuestionDeckEntity,
    questions: List<QuestionEntity>,
    dailyAnswers: List<DailyAnswerEntity>,
    partnerName: String,
    onDismiss: () -> Unit,
    onSubmit: (QuestionEntity, String) -> Unit
) {
    if (questions.isEmpty()) return
    var index by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf("") }
    val q = questions[index.coerceIn(0, questions.lastIndex)]
    val existing = dailyAnswers.firstOrNull { it.id == "deck_${q.id}" }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(deck.title, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Question ${index + 1} of ${questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close deck")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(q.prompt, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))

                if (existing?.myAnswer?.isNotBlank() == true) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Your answer", style = MaterialTheme.typography.labelSmall)
                            Text(existing.myAnswer, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (existing.isRevealed) "$partnerName: ${existing.partnerAnswer}" else "Waiting for $partnerName to answer blindly…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (q.format == "THIS_OR_THAT" || q.format == "GUESS_WHO") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { onSubmit(q, q.optionA) }, modifier = Modifier.weight(1f)) { Text(q.optionA) }
                        FilledTonalButton(onClick = { onSubmit(q, q.optionB) }, modifier = Modifier.weight(1f)) { Text(q.optionB) }
                    }
                } else {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Your answer…") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSubmit(q, draft)
                                draft = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Lock In Answer") }
                }

                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(
                        onClick = { if (index > 0) index-- },
                        enabled = index > 0
                    ) { Text("Previous") }
                    Button(
                        onClick = { if (index < questions.lastIndex) index++ else onDismiss() }
                    ) { Text(if (index < questions.lastIndex) "Next" else "Done") }
                }
            }
        }
    }
}

@Composable
private fun ThreadDetailDialog(
    thread: InboxThreadEntity,
    replies: List<InboxReplyEntity>,
    myDeviceId: String,
    partnerName: String,
    onDismiss: () -> Unit,
    onSendReply: (String) -> Unit
) {
    var replyText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(thread.title, style = MaterialTheme.typography.headlineMedium)
                        Text(thread.prompt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close thread")
                    }
                }
                if (thread.myAnswer.isNotBlank() || thread.partnerAnswer.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (thread.myAnswer.isNotBlank()) {
                            item {
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text("You: ${thread.myAnswer}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                        if (thread.partnerAnswer.isNotBlank()) {
                            item {
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text("$partnerName: ${thread.partnerAnswer}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (replies.isEmpty()) {
                        Text("Start the conversation below", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        replies.takeLast(8).forEach { rep ->
                            val isMe = rep.senderDeviceId == myDeviceId
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = rep.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Reply privately…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (replyText.isNotBlank()) {
                                    onSendReply(replyText)
                                    replyText = ""
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                onSendReply(replyText)
                                replyText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply")
                    }
                }
            }
        }
    }
}
