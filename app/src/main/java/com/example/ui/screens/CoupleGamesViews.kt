package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.games.CoupleGameDecks
import com.example.data.games.DesireDiceState
import com.example.data.games.RoleplayState
import com.example.data.games.RouletteState
import com.example.data.games.TruthOrDareState
import com.example.data.local.CoupleStateEntity
import com.example.ui.components.LovoraCard
import kotlinx.coroutines.delay

@Composable
private fun HeatLevelRow(
    selected: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    val levels = listOf(
        "SWEET" to "Sweet",
        "FLIRTY" to "Flirty",
        "SPICY" to "Spicy"
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        levels.forEach { (key, label) ->
            FilterChip(
                selected = selected == key,
                onClick = { onSelect(key) },
                leadingIcon = {
                    val icon = when (key) {
                        "SPICY" -> Icons.Rounded.LocalFireDepartment
                        "FLIRTY" -> Icons.Rounded.Favorite
                        else -> Icons.Rounded.AutoAwesome
                    }
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_heat_${key.lowercase()}")
            )
        }
    }
}

@Composable
fun TruthOrDareCard(
    tod: TruthOrDareState,
    onInvite: () -> Unit,
    onSelectHeat: (String) -> Unit,
    onDraw: (String) -> Unit,
    onComplete: (String) -> Unit,
    onAddCustom: (String, String) -> Unit
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    LovoraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Truth or Dare", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${tod.completedCount} completed · ${tod.heatLevel.lowercase().replaceFirstChar { it.uppercase() }} deck",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedButton(
                onClick = onInvite,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("tod_invite_button")
            ) { Text("Invite", maxLines = 1) }
        }
        Spacer(Modifier.height(10.dp))
        HeatLevelRow(selected = tod.heatLevel, onSelect = onSelectHeat, tagPrefix = "tod")
        Spacer(Modifier.height(12.dp))

        val cardGradient = when {
            tod.activeType == "DARE" && tod.heatLevel == "SPICY" -> Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.primaryContainer)
            )
            tod.activeType == "TRUTH" -> Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.surfaceVariant)
            )
            else -> Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f), MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f))
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(cardGradient)
        ) {
            AnimatedContent(
                targetState = tod.currentPrompt,
                label = "tod_prompt_anim"
            ) { prompt ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (prompt.isBlank()) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (tod.turnName.isNotBlank()) "Next up: ${tod.turnName}" else "Pick Truth, Dare, or Surprise!",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Cards sync instantly to your partner's screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = "${tod.activeType} · ${tod.heatLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (tod.turnName.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Drawn by ${tod.turnName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
                onClick = { onDraw("TRUTH") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tod_draw_truth")
            ) { Text("Truth", maxLines = 1) }
            Button(
                onClick = { onDraw("DARE") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tod_draw_dare")
            ) { Text("Dare", maxLines = 1) }
            OutlinedButton(
                onClick = { onDraw("RANDOM") },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.testTag("tod_draw_random")
            ) { Text("Mix", maxLines = 1) }
        }

        if (tod.currentPrompt.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onComplete("DONE") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tod_done_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Done!")
                }
                OutlinedButton(
                    onClick = { onComplete("SKIPPED") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tod_skip_button")
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Skip")
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { showCustomDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tod_add_custom_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Write your own Truth or Dare")
        }

        if (tod.history.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("Recent Cards", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tod.history.takeLast(4).reversed().forEach { h ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = "${h.type} · ${h.heatLevel} · ${h.completedBy} (${h.status.lowercase()})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(h.prompt, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var customType by remember { mutableStateOf("DARE") }
        var customText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Add Custom Card (${tod.heatLevel})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = customType == "TRUTH",
                            onClick = { customType = "TRUTH" },
                            label = { Text("Truth") }
                        )
                        FilterChip(
                            selected = customType == "DARE",
                            onClick = { customType = "DARE" },
                            label = { Text("Dare") }
                        )
                    }
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it },
                        placeholder = { Text("Write a playful prompt for your partner…") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customText.isNotBlank()) {
                            onAddCustom(customType, customText)
                            showCustomDialog = false
                        }
                    },
                    enabled = customText.isNotBlank()
                ) { Text("Add & Deal") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun RoleplayCard(
    couple: CoupleStateEntity,
    rp: RoleplayState,
    onInvite: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectScenario: (String) -> Unit,
    onSwapRoles: () -> Unit,
    onDealTwist: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val categories = listOf("ALL" to "All", "ROMANTIC" to "Romantic", "PLAYFUL" to "Playful", "SPICY" to "Flirty & Spicy")
    val filteredScenarios = remember(rp.category) {
        if (rp.category == "ALL") CoupleGameDecks.roleplayScenarios
        else CoupleGameDecks.roleplayScenarios.filter { it.category == rp.category }
    }
    val myRole = if (!rp.swappedRoles) rp.roleA else rp.roleB
    val partnerRole = if (!rp.swappedRoles) rp.roleB else rp.roleA

    LovoraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Roleplay Studio", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Pick a scene, swap roles, and play live in character",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedButton(
                onClick = onInvite,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("rp_invite_button")
            ) { Text("Invite", maxLines = 1) }
        }
        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { (key, label) ->
                FilterChip(
                    selected = rp.category == key,
                    onClick = { onSelectCategory(key) },
                    label = { Text(label, maxLines = 1) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredScenarios) { sc ->
                val active = sc.id == rp.scenarioId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (active) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    onClick = { onSelectScenario(sc.id) }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(sc.vibe, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(sc.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TheaterComedy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(rp.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                        Text(
                            rp.vibe,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(rp.setting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("YOU (${couple.myName})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(myRole, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("PARTNER (${couple.partnerName})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text(partnerRole, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Opening line: \"${rp.opener}\"",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (rp.activeTwist.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = rp.activeTwist,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onSwapRoles,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rp_swap_roles")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Swap Roles", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onDealTwist,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rp_deal_twist")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Plot Twist", maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Live Scene Chat", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        if (rp.messages.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Deliver the opening line or improvise your own below!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rp.messages.takeLast(8).forEach { msg ->
                    val isMine = msg.senderName == couple.myName
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isMine) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = "${msg.roleLabel} · ${msg.senderName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Text(msg.text, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Say something as $myRole…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (draft.isNotBlank()) {
                        onSendMessage(draft)
                        draft = ""
                    }
                }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("rp_chat_input")
            )
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendMessage(draft)
                        draft = ""
                    }
                },
                modifier = Modifier.testTag("rp_chat_send")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send line")
            }
        }
    }
}

@Composable
fun DesireDiceCard(
    dice: DesireDiceState,
    onInvite: () -> Unit,
    onSelectHeat: (String) -> Unit,
    onRoll: () -> Unit
) {
    var bounce by remember { mutableStateOf(false) }
    LaunchedEffect(dice.rollCount) {
        if (dice.rollCount > 0) {
            bounce = true
            delay(280)
            bounce = false
        }
    }
    val diceScale by animateFloatAsState(
        targetValue = if (bounce) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dice_scale"
    )

    LovoraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Desire Dice", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (dice.rolledBy.isNotBlank()) "Rolled by ${dice.rolledBy} · Roll #${dice.rollCount}"
                    else "Roll 3 synced dice for playful couple dares",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedButton(
                onClick = onInvite,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("dice_invite_button")
            ) { Text("Invite", maxLines = 1) }
        }
        Spacer(Modifier.height(10.dp))
        HeatLevelRow(selected = dice.heatLevel, onSelect = onSelectHeat, tagPrefix = "dice")
        Spacer(Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .scale(diceScale)
        ) {
            DieTile(
                label = "ACTION",
                value = dice.action,
                container = MaterialTheme.colorScheme.primaryContainer,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            DieTile(
                label = "SPOT",
                value = dice.target,
                container = MaterialTheme.colorScheme.secondaryContainer,
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            DieTile(
                label = "TIME",
                value = dice.duration,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRoll,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("dice_roll_button")
        ) {
            Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Roll Desire Dice")
        }

        if (dice.history.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Recent Rolls", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                dice.history.reversed().forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(entry, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DieTile(
    label: String,
    value: String,
    container: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = container,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.height(112.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                maxLines = 2
            )
        }
    }
}

@Composable
fun LoveRouletteCard(
    roulette: RouletteState,
    onInvite: () -> Unit,
    onSelectHeat: (String) -> Unit,
    onSpin: () -> Unit,
    onMarkDone: () -> Unit
) {
    val segments = CoupleGameDecks.rouletteSegments[roulette.heatLevel].orEmpty()
    val animatedAngle by animateFloatAsState(
        targetValue = roulette.rotationDegrees,
        animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
        label = "roulette_spin"
    )

    val sliceColors = listOf(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    )
    val pointerColor = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.surface

    LovoraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Love Roulette", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (roulette.spunBy.isNotBlank()) "Last spin by ${roulette.spunBy} · Spin #${roulette.spinCount}"
                    else "Spin the wheel for a shared surprise",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedButton(
                onClick = onInvite,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("roulette_invite_button")
            ) { Text("Invite", maxLines = 1) }
        }
        Spacer(Modifier.height(10.dp))
        HeatLevelRow(selected = roulette.heatLevel, onSelect = onSelectHeat, tagPrefix = "roulette")
        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(226.dp),
            contentAlignment = Alignment.Center
        ) {
            // Spinning Wheel
            Canvas(
                modifier = Modifier
                    .size(204.dp)
                    .rotate(animatedAngle)
                    .semantics { contentDescription = "Love Roulette spinning wheel with ${segments.size} challenges" }
            ) {
                val count = segments.size.coerceAtLeast(1)
                val sweep = 360f / count
                val d = size.minDimension
                val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                val wheelSize = Size(d, d)

                for (i in 0 until count) {
                    val startAngle = -90f + i * sweep
                    drawArc(
                        color = sliceColors[i % sliceColors.size],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = wheelSize
                    )
                    drawArc(
                        color = borderColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = wheelSize,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                    )
                }
                drawCircle(color = pointerColor, radius = d * 0.11f)
                drawCircle(color = borderColor, radius = d * 0.06f)
            }
            // Top Pointer Triangle
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(24.dp)
            ) {
                val path = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(path, color = pointerColor)
            }
        }

        // Result Banner
        if (roulette.lastResult.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (roulette.completed) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (roulette.completed) "COMPLETED!" else "WHEEL LANDED ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(roulette.lastResult, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (!roulette.completed) {
                        FilledTonalButton(
                            onClick = onMarkDone,
                            modifier = Modifier.testTag("roulette_done_button")
                        ) { Text("Done!") }
                    } else {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onSpin,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("roulette_spin_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Spin the Wheel")
        }

        Spacer(Modifier.height(10.dp))
        Text("On this wheel (${roulette.heatLevel}):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(
            text = segments.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
