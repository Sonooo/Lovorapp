package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.games.ConnectFourState
import com.example.data.games.DesireDiceState
import com.example.data.games.DrawGuessState
import com.example.data.games.RoleplayState
import com.example.data.games.RouletteState
import com.example.data.games.TicTacToeState
import com.example.data.games.TruthOrDareState
import com.example.data.local.CoupleStateEntity
import com.example.data.p2p.DrawStroke
import com.example.ui.components.LovoraCard
import com.example.ui.components.StrokeCanvasPreview

private data class GameTileMeta(
    val id: String,
    val label: String,
    val badge: String,
    val icon: ImageVector,
    val tag: String
)

private val ArcadeGames = listOf(
    GameTileMeta("TOD", "Truth or Dare", "Spicy", Icons.Rounded.LocalFireDepartment, "game_tab_tod"),
    GameTileMeta("RP", "Roleplays", "Live Chat", Icons.Rounded.TheaterComedy, "game_tab_rp"),
    GameTileMeta("DICE", "Desire Dice", "Flirty", Icons.Rounded.Casino, "game_tab_dice"),
    GameTileMeta("ROULETTE", "Roulette", "Spin", Icons.Rounded.AutoAwesome, "game_tab_roulette"),
    GameTileMeta("DG", "Draw & Guess", "Doodle", Icons.Rounded.Brush, "game_tab_dg"),
    GameTileMeta("TTT", "Tic Tac Toe", "Classic", Icons.Rounded.Tag, "game_tab_ttt"),
    GameTileMeta("C4", "Connect 4", "Classic", Icons.Rounded.GridOn, "game_tab_c4")
)

@Composable
fun GamesScreen(
    couple: CoupleStateEntity,
    ttt: TicTacToeState,
    c4: ConnectFourState,
    dg: DrawGuessState,
    tod: TruthOrDareState,
    rp: RoleplayState,
    dice: DesireDiceState,
    roulette: RouletteState,
    onSendInvite: (String) -> Unit,
    onClearInvite: () -> Unit,
    onPlayTtt: (Int) -> Unit,
    onResetTtt: () -> Unit,
    onPlayC4: (Int) -> Unit,
    onResetC4: () -> Unit,
    onUpdateDgStrokes: (List<DrawStroke>) -> Unit,
    onSubmitDgGuess: (String) -> Unit,
    onNextDgRound: (String) -> Unit,
    onSetTodHeat: (String) -> Unit,
    onDrawTod: (String) -> Unit,
    onCompleteTod: (String) -> Unit,
    onAddCustomTod: (String, String) -> Unit,
    onSetRpCategory: (String) -> Unit,
    onSelectRpScenario: (String) -> Unit,
    onSwapRpRoles: () -> Unit,
    onDealRpTwist: () -> Unit,
    onSendRpMessage: (String) -> Unit,
    onSetDiceHeat: (String) -> Unit,
    onRollDice: () -> Unit,
    onSetRouletteHeat: (String) -> Unit,
    onSpinRoulette: () -> Unit,
    onCompleteRoulette: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGameId by remember { mutableStateOf("TOD") }
    var dgPack by remember { mutableStateOf("COZY") }
    var showDgCanvas by remember { mutableStateOf(false) }
    var guessDraft by remember { mutableStateOf("") }

    val totalMe = couple.winsTttMe + couple.winsC4Me + couple.winsDgMe
    val totalPartner = couple.winsTttPartner + couple.winsC4Partner + couple.winsDgPartner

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
                    text = "Games Arcade",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "7 playful & spicy 2-player games synced live",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Active Invite Banner
            if (couple.activeGameInvite.isNotBlank()) {
                item {
                    LovoraCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentPadding = 12.dp,
                        onClick = {
                            val inv = couple.activeGameInvite.lowercase()
                            selectedGameId = when {
                                inv.contains("truth") || inv.contains("dare") -> "TOD"
                                inv.contains("role") -> "RP"
                                inv.contains("dice") -> "DICE"
                                inv.contains("roulette") || inv.contains("wheel") -> "ROULETTE"
                                inv.contains("connect") -> "C4"
                                inv.contains("draw") -> "DG"
                                else -> "TTT"
                            }
                        },
                        modifier = Modifier.testTag("active_invite_banner")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Active invite: ${couple.activeGameInvite}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Tap to jump straight in",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                )
                            }
                            IconButton(onClick = onClearInvite) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss invite", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Scoreboard Card
            item {
                LovoraCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(couple.myName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("$totalMe", style = MaterialTheme.typography.headlineMedium)
                            Text("arcade wins", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = "Shared scoreboard",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                "${tod.completedCount} dares",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(couple.partnerName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("$totalPartner", style = MaterialTheme.typography.headlineMedium)
                            Text("arcade wins", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Scrollable Game Launcher Shelf
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ArcadeGames) { meta ->
                        val active = selectedGameId == meta.id
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            tonalElevation = if (active) 3.dp else 1.dp,
                            onClick = { selectedGameId = meta.id },
                            modifier = Modifier.testTag(meta.tag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    meta.icon,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(meta.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    Text(
                                        meta.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (selectedGameId) {
                "TOD" -> item {
                    TruthOrDareCard(
                        tod = tod,
                        onInvite = { onSendInvite("Truth or Dare") },
                        onSelectHeat = onSetTodHeat,
                        onDraw = onDrawTod,
                        onComplete = onCompleteTod,
                        onAddCustom = onAddCustomTod
                    )
                }

                "RP" -> item {
                    RoleplayCard(
                        couple = couple,
                        rp = rp,
                        onInvite = { onSendInvite("Roleplay: ${rp.title}") },
                        onSelectCategory = onSetRpCategory,
                        onSelectScenario = onSelectRpScenario,
                        onSwapRoles = onSwapRpRoles,
                        onDealTwist = onDealRpTwist,
                        onSendMessage = onSendRpMessage
                    )
                }

                "DICE" -> item {
                    DesireDiceCard(
                        dice = dice,
                        onInvite = { onSendInvite("Desire Dice") },
                        onSelectHeat = onSetDiceHeat,
                        onRoll = onRollDice
                    )
                }

                "ROULETTE" -> item {
                    LoveRouletteCard(
                        roulette = roulette,
                        onInvite = { onSendInvite("Love Roulette") },
                        onSelectHeat = onSetRouletteHeat,
                        onSpin = onSpinRoulette,
                        onMarkDone = onCompleteRoulette
                    )
                }

                "TTT" -> item {
                    LovoraCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Tic Tac Toe", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = when (ttt.winnerSymbol) {
                                        "X" -> "${couple.myName} (X) wins!"
                                        "O" -> "${couple.partnerName} (O) wins!"
                                        "DRAW" -> "Friendly draw!"
                                        else -> "Turn: ${ttt.nextSymbol}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { onSendInvite("Tic Tac Toe") }) { Text("Invite") }
                                FilledTonalButton(onClick = onResetTtt, modifier = Modifier.testTag("ttt_rematch_button")) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Rematch", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (row in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (col in 0 until 3) {
                                        val idx = row * 3 + col
                                        val cell = ttt.board[idx]
                                        val isWin = idx in ttt.winningIndices
                                        val bg by animateColorAsState(
                                            if (isWin) MaterialTheme.colorScheme.tertiaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            label = "ttt_cell"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(bg)
                                                .border(
                                                    BorderStroke(
                                                        if (isWin) 2.dp else 1.dp,
                                                        if (isWin) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
                                                    ),
                                                    RoundedCornerShape(18.dp)
                                                )
                                                .clickable { onPlayTtt(idx) }
                                                .semantics {
                                                    contentDescription = "Row ${row + 1}, Column ${col + 1}, ${if (cell.isBlank()) "empty" else cell}"
                                                }
                                                .testTag("ttt_cell_$idx"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cell,
                                                fontSize = 36.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (cell == "X") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "C4" -> item {
                    LovoraCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Four in a Row", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = when (c4.winnerColor) {
                                        "R" -> "Rose disc wins!"
                                        "Y" -> "Honey gold disc wins!"
                                        "DRAW" -> "Board is full — draw!"
                                        else -> "Tap a column · Next: ${if (c4.nextColor == "R") "Rose" else "Gold"}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { onSendInvite("Connect 4") }) { Text("Invite") }
                                FilledTonalButton(onClick = onResetC4, modifier = Modifier.testTag("c4_rematch_button")) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset board", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (r in 0 until c4.rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        for (c in 0 until c4.cols) {
                                            val idx = r * c4.cols + c
                                            val token = c4.board[idx]
                                            val isWin = idx in c4.winningIndices
                                            val discColor by animateColorAsState(
                                                when (token) {
                                                    "R" -> MaterialTheme.colorScheme.primary
                                                    "Y" -> MaterialTheme.colorScheme.tertiary
                                                    else -> MaterialTheme.colorScheme.surface
                                                },
                                                label = "c4_disc"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(CircleShape)
                                                    .background(discColor)
                                                    .border(
                                                        width = if (isWin) 3.dp else 1.dp,
                                                        color = if (isWin) Color.White else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable { onPlayC4(c) }
                                                    .semantics { contentDescription = "Drop disc in column ${c + 1}" }
                                                    .testTag("c4_col_$c")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "DG" -> item {
                    var revealWord by remember(dg.word) { mutableStateOf(false) }
                    val wordVisible = revealWord || dg.solvedBy.isNotBlank()
                    LovoraCard {
                        Text("Draw & Guess", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (dg.solvedBy.isNotBlank()) "Solved by ${dg.solvedBy}! Word: ${dg.word}"
                            else "Hint: ${dg.hint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        // Theme Pack Chips (Cozy, Date Night, Flirty/Spicy)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("COZY" to "Cozy", "DATE" to "Date Night", "SPICY" to "Flirty").forEach { (key, label) ->
                                FilterChip(
                                    selected = dgPack == key,
                                    onClick = {
                                        dgPack = key
                                        onNextDgRound(key)
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("dg_pack_${key.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSendInvite("Draw & Guess") },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) { Text("Invite", maxLines = 1) }
                            FilledTonalButton(
                                onClick = { onNextDgRound(dgPack) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("dg_new_round_button")
                            ) {
                                Text("New Word", maxLines = 1)
                            }
                            if (dg.strokes.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onUpdateDgStrokes(emptyList()) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) { Text("Clear", maxLines = 1) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FilterChip(
                            selected = wordVisible,
                            onClick = { if (dg.solvedBy.isBlank()) revealWord = !revealWord },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (wordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(if (wordVisible) "Secret word: ${dg.word}" else "Show word (Drawer only)")
                            },
                            modifier = Modifier.testTag("dg_reveal_word_chip")
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showDgCanvas = true }
                        ) {
                            StrokeCanvasPreview(strokes = dg.strokes, modifier = Modifier.fillMaxSize())
                            FilledTonalButton(
                                onClick = { showDgCanvas = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .testTag("dg_open_canvas_button")
                            ) {
                                Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Draw Clue")
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (dg.guesses.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                dg.guesses.takeLast(5).forEach { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (msg.isCorrect) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${msg.senderName}: ${msg.text}" + if (msg.isCorrect) " ✓" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = guessDraft,
                                onValueChange = { guessDraft = it },
                                placeholder = { Text("Type your guess…") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (guessDraft.isNotBlank()) {
                                            onSubmitDgGuess(guessDraft)
                                            guessDraft = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dg_guess_input")
                            )
                            Button(
                                onClick = {
                                    if (guessDraft.isNotBlank()) {
                                        onSubmitDgGuess(guessDraft)
                                        guessDraft = ""
                                    }
                                },
                                modifier = Modifier.testTag("dg_guess_submit")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Submit guess")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showDgCanvas) {
        DrawingBoardDialog(
            initialStrokes = dg.strokes,
            onDismiss = { showDgCanvas = false },
            onSend = { updatedStrokes, _ ->
                onUpdateDgStrokes(updatedStrokes)
                showDgCanvas = false
            }
        )
    }
}
