package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LovoraRepository
import com.example.data.local.CoupleStateEntity
import com.example.data.local.DrawingSnapshotEntity
import com.example.data.local.PingEventEntity
import com.example.data.local.TodoItemEntity
import com.example.data.p2p.DrawStroke
import com.example.data.p2p.PeerConnectionState
import com.example.ui.components.CouplePhotoRenderer
import com.example.ui.components.LovoraCard
import com.example.ui.components.PresencePill
import com.example.ui.components.StrokeCanvasPreview
import kotlin.math.abs

@Composable
fun HomeScreen(
    couple: CoupleStateEntity,
    peerState: PeerConnectionState,
    todos: List<TodoItemEntity>,
    recentPings: List<PingEventEntity>,
    latestDrawing: DrawingSnapshotEntity?,
    thumbMatchPulse: Boolean,
    decodeStrokes: (String?) -> List<DrawStroke>,
    onOpenPair: () -> Unit,
    onRestoreStreak: () -> Unit,
    onPickPhotoUri: (android.net.Uri) -> Unit,
    onSetPhotoUrl: (String) -> Unit,
    onSendPing: (String) -> Unit,
    onThumbHoldChanged: (Boolean) -> Unit,
    onSendThinkingOfYou: () -> Unit,
    onSendDrawing: (List<DrawStroke>, String) -> Unit,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (TodoItemEntity) -> Unit,
    onDeleteTodo: (TodoItemEntity) -> Unit,
    onOpenDailyQuestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDrawingDialog by remember { mutableStateOf(false) }
    var showPhotoUrlDialog by remember { mutableStateOf(false) }
    var newTodoText by remember { mutableStateOf("") }
    var isHoldingThumb by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickPhotoUri(uri)
    }

    val strokes = remember(latestDrawing?.strokesJson) { decodeStrokes(latestDrawing?.strokesJson) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lovora",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${couple.myName} & ${couple.partnerName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PresencePill(
                        mode = peerState.mode,
                        partnerOnline = peerState.partnerOnline,
                        partnerName = couple.partnerName
                    )
                }
            }

            // Partner Status & P2P Pairing Strip
            item {
                LovoraCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentPadding = 14.dp,
                    onClick = if (!peerState.partnerOnline) onOpenPair else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (peerState.partnerOnline) Icons.Rounded.Favorite else Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (peerState.partnerOnline) "${couple.partnerName}'s status" else "Direct Peer-to-Peer Link",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (peerState.partnerOnline) couple.partnerStatusText else "Tap to host or enter partner's 6-char code",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!peerState.partnerOnline) {
                            FilledTonalButton(
                                onClick = onOpenPair,
                                modifier = Modifier.testTag("home_pair_button")
                            ) {
                                Text("Pair")
                            }
                        }
                    }
                }
            }

            // Bento Row 1: Streak & Gems
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LovoraCard(
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Day streak",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Day Streak",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${couple.streakCount}",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (couple.missedStreakCount > 0) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = onRestoreStreak,
                                enabled = couple.gemBalance >= 20,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.testTag("restore_streak_button")
                            ) {
                                Text(
                                    text = "Restore ${couple.missedStreakCount}d (-20 gems)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        } else {
                            Text(
                                text = "Keep answering daily",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    LovoraCard(
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Diamond,
                                contentDescription = "Gems balance",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Gem Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${couple.gemBalance}",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "+10 free gems daily",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Shared Photo Frame
            item {
                LovoraCard(contentPadding = 12.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        CouplePhotoRenderer(
                            base64Data = couple.sharedPhotoBase64,
                            photoUrl = couple.sharedPhotoUrl,
                            contentDescription = "Shared couple photo frame",
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_photo_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.PhotoLibrary,
                                        contentDescription = "Pick photo from gallery",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                TextButton(
                                    onClick = { showPhotoUrlDialog = true },
                                    modifier = Modifier.testTag("photo_url_button")
                                ) {
                                    Text("URL", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Affection Pings
            item {
                LovoraCard {
                    Text(
                        text = "Quick Affection Pings",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (recentPings.isNotEmpty()) {
                            "Latest: ${recentPings.first().fromName} sent a ${recentPings.first().type.lowercase()}"
                        } else "Send a gentle real-time nudge directly to your partner",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PingButton(
                            label = "Hug",
                            icon = Icons.Rounded.VolunteerActivism,
                            onClick = { onSendPing("HUG") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ping_hug_button")
                        )
                        PingButton(
                            label = "Kiss",
                            icon = Icons.Rounded.Favorite,
                            onClick = { onSendPing("KISS") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ping_kiss_button")
                        )
                        PingButton(
                            label = "Wink",
                            icon = Icons.Rounded.Mood,
                            onClick = { onSendPing("WINK") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ping_wink_button")
                        )
                    }
                }
            }

            // Thumb Touch + Daily Question shortcut Row
            item {
                val infinite = rememberInfiniteTransition(label = "thumb_pulse")
                val pulseScale by infinite.animateFloat(
                    initialValue = 1f,
                    targetValue = if (isHoldingThumb || thumbMatchPulse) 1.12f else 1.02f,
                    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
                    label = "pulse_scale"
                )
                val cardBg by animateColorAsState(
                    targetValue = when {
                        thumbMatchPulse -> MaterialTheme.colorScheme.tertiaryContainer
                        isHoldingThumb -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    },
                    label = "thumb_bg"
                )

                LovoraCard(containerColor = cardBg) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Press-and-hold pad
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(
                                                alpha = if (isHoldingThumb || thumbMatchPulse) 0.38f else 0.16f
                                            ),
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown()
                                        isHoldingThumb = true
                                        val startedAt = System.currentTimeMillis()
                                        onThumbHoldChanged(true)
                                        waitForUpOrCancellation()
                                        val heldMs = System.currentTimeMillis() - startedAt
                                        isHoldingThumb = false
                                        onThumbHoldChanged(false)
                                        if (heldMs > 600L && !thumbMatchPulse &&
                                            abs(System.currentTimeMillis() - couple.partnerHoldTimestamp) > 10_000L
                                        ) {
                                            onSendThinkingOfYou()
                                        }
                                    }
                                }
                                .semantics {
                                    contentDescription = "Press and hold thumb touch pad"
                                }
                                .testTag("thumb_touch_pad"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Press and hold thumb touch pad",
                                tint = if (thumbMatchPulse) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Thumb Touch",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    thumbMatchPulse -> "Synced together right now!"
                                    isHoldingThumb -> "Holding… keep pressing for warmth"
                                    else -> "Press & hold together for a chime and pulse. Holding solo sends a 'Thinking of you' card."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onOpenDailyQuestion,
                                modifier = Modifier.testTag("home_daily_q_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Daily Question")
                            }
                        }
                    }
                }
            }

            // Shared Drawing Board Widget
            item {
                LovoraCard(
                    onClick = { showDrawingDialog = true },
                    modifier = Modifier.testTag("home_drawing_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shared Drawing Board",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (latestDrawing != null) {
                                    "By ${latestDrawing.senderName} · ${latestDrawing.caption}"
                                } else "Tap to doodle a note for your partner",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(onClick = { showDrawingDialog = true }) {
                            Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Draw")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        StrokeCanvasPreview(
                            strokes = strokes,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (strokes.isEmpty()) {
                            Text(
                                text = "Your live doodle wall is waiting for its first sketch",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }

            // Shared Couple To-Do List
            item {
                LovoraCard {
                    Text(
                        text = "Shared To-Do List",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTodoText,
                            onValueChange = { newTodoText = it },
                            placeholder = { Text("Add a plan or errand…") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (newTodoText.isNotBlank()) {
                                        onAddTodo(newTodoText)
                                        newTodoText = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("todo_input")
                        )
                        Button(
                            onClick = {
                                if (newTodoText.isNotBlank()) {
                                    onAddTodo(newTodoText)
                                    newTodoText = ""
                                }
                            },
                            modifier = Modifier.testTag("todo_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add to-do")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (todos.isEmpty()) {
                        Text(
                            text = "No shared tasks yet — add movie picks, grocery items, or weekend plans.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        todos.forEach { todo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleTodo(todo) }) {
                                    Icon(
                                        imageVector = if (todo.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Toggle task completion",
                                        tint = if (todo.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = todo.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (todo.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = { onDeleteTodo(todo) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete task",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showDrawingDialog) {
        DrawingBoardDialog(
            initialStrokes = strokes,
            onDismiss = { showDrawingDialog = false },
            onSend = { updatedStrokes, caption ->
                onSendDrawing(updatedStrokes, caption)
                showDrawingDialog = false
            }
        )
    }

    if (showPhotoUrlDialog) {
        var urlText by remember { mutableStateOf(couple.sharedPhotoUrl) }
        AlertDialog(
            onDismissRequest = { showPhotoUrlDialog = false },
            title = { Text("Paste Shared Photo URL") },
            text = {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetPhotoUrl(urlText)
                    showPhotoUrlDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (couple.sharedPhotoUrl.isNotBlank() || couple.sharedPhotoBase64.isNotBlank()) {
                        TextButton(onClick = {
                            onSetPhotoUrl("")
                            showPhotoUrlDialog = false
                        }) { Text("Reset Default") }
                    }
                    TextButton(onClick = { showPhotoUrlDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun PingButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
        modifier = modifier
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
