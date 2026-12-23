package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.p2p.DrawStroke
import com.example.data.p2p.StrokePoint

private val BrushPalette = listOf(
    "Terracotta Rose" to Color(0xFFC85A6B),
    "Plum Espresso" to Color(0xFF2B1F22),
    "Dusty Sage" to Color(0xFF557C70),
    "Honey Gold" to Color(0xFFD18E39),
    "Slate Blue" to Color(0xFF5C729B),
    "Blush Petal" to Color(0xFFE79FA8)
)

@Composable
fun DrawingBoardDialog(
    initialStrokes: List<DrawStroke>,
    onDismiss: () -> Unit,
    onSend: (List<DrawStroke>, String) -> Unit
) {
    val strokes = remember { mutableStateListOf<DrawStroke>().apply { addAll(initialStrokes) } }
    var activeStrokePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(BrushPalette.first().second) }
    var brushSize by remember { mutableFloatStateOf(10f) }
    var caption by remember { mutableStateOf("") }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shared Drawing Board",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sketch something sweet — syncs live to your partner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close drawing board")
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Interactive Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFFCF9))
                        .border(
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                            RoundedCornerShape(20.dp)
                        )
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(selectedColor, brushSize) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    activeStrokePoints = listOf(
                                        StrokePoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f))
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    val pt = StrokePoint(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                    activeStrokePoints = activeStrokePoints + pt
                                },
                                onDragEnd = {
                                    if (activeStrokePoints.isNotEmpty()) {
                                        strokes.add(
                                            DrawStroke(
                                                colorHex = selectedColor.toArgb().toLong() and 0xFFFFFFFFL,
                                                strokeWidth = brushSize,
                                                points = activeStrokePoints
                                            )
                                        )
                                        activeStrokePoints = emptyList()
                                    }
                                },
                                onDragCancel = { activeStrokePoints = emptyList() }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        for (stroke in strokes) {
                            drawSingleStroke(stroke, size.width, size.height, size.minDimension)
                        }
                        if (activeStrokePoints.isNotEmpty()) {
                            drawSingleStroke(
                                DrawStroke(
                                    colorHex = selectedColor.toArgb().toLong() and 0xFFFFFFFFL,
                                    strokeWidth = brushSize,
                                    points = activeStrokePoints
                                ),
                                size.width,
                                size.height,
                                size.minDimension
                            )
                        }
                    }
                    if (strokes.isEmpty() && activeStrokePoints.isEmpty()) {
                        Text(
                            text = "Draw here with your finger",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Color Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrushPalette.forEach { (name, swatch) ->
                        val isSelected = swatch == selectedColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White,
                                    shape = CircleShape
                                )
                                .semantics {
                                    contentDescription = if (isSelected) "$name brush color, selected" else "$name brush color"
                                }
                                .clickable { selectedColor = swatch }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Brush Size Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Brush",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Slider(
                        value = brushSize,
                        onValueChange = { brushSize = it },
                        valueRange = 4f..28f,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${brushSize.toInt()}px",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text("Add a little note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawing_caption_input")
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.testTag("drawing_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = { strokes.clear() },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.testTag("drawing_clear_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                    }
                    Button(
                        onClick = { onSend(strokes.toList(), caption.trim()) },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawing_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send to Partner")
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSingleStroke(
    stroke: DrawStroke,
    width: Float,
    height: Float,
    minDim: Float
) {
    if (stroke.points.isEmpty()) return
    val color = Color(stroke.colorHex.toULong())
    if (stroke.points.size == 1) {
        val p = stroke.points.first()
        drawCircle(
            color = color,
            radius = (stroke.strokeWidth * minDim / 420f).coerceAtLeast(3f),
            center = Offset(p.x * width, p.y * height)
        )
    } else {
        val path = Path().apply {
            val first = stroke.points.first()
            moveTo(first.x * width, first.y * height)
            for (i in 1 until stroke.points.size) {
                val pt = stroke.points[i]
                lineTo(pt.x * width, pt.y * height)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = (stroke.strokeWidth * minDim / 240f).coerceAtLeast(3f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
