package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DateIdeaEntity
import com.example.ui.components.LovoraCard

private val DateCategories = listOf(
    "All", "Outdoor", "Cozy Night In", "Foodie", "Creative",
    "Adventure", "Long Distance", "Budget", "Spontaneous"
)

@Composable
fun DatesScreen(
    ideas: List<DateIdeaEntity>,
    onToggleSaveBucket: (DateIdeaEntity) -> Unit,
    onUpdateBucketItem: (DateIdeaEntity, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Explore, 1 = Bucket List
    var selectedCategory by remember { mutableStateOf("All") }
    var energyFilter by remember { mutableStateOf("ALL") } // ALL, LOW, MEDIUM, HIGH
    var longDistanceOnly by remember { mutableStateOf(false) }
    var editingDateIdea by remember { mutableStateOf<DateIdeaEntity?>(null) }

    val filteredIdeas = remember(ideas, selectedCategory, energyFilter, longDistanceOnly, mode) {
        if (mode == 1) {
            ideas.filter { it.isSavedToBucket }
        } else {
            ideas.filter { idea ->
                (selectedCategory == "All" || idea.category == selectedCategory) &&
                    (energyFilter == "ALL" || idea.energyLevel == energyFilter) &&
                    (!longDistanceOnly || idea.isLongDistance)
            }
        }
    }
    val savedCount = remember(ideas) { ideas.count { it.isSavedToBucket } }
    val plannedCount = remember(ideas) { ideas.count { it.isSavedToBucket && it.bucketStatus != "COMPLETED" } }
    val completedCount = remember(ideas) { ideas.count { it.isSavedToBucket && it.bucketStatus == "COMPLETED" } }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Plans & Dates",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${ideas.size} curated ideas across 8 moods — save favorites to your shared bucket list",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("dates_explore_tab")
                    ) { Text("Explore (${ideas.size})") }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("dates_bucket_tab")
                    ) { Text("Bucket List ($savedCount)") }
                }
            }

            if (mode == 0) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DateCategories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "Any Energy", "LOW" to "Low", "MEDIUM" to "Medium", "HIGH" to "High").forEach { (key, label) ->
                            item {
                                FilterChip(
                                    selected = energyFilter == key,
                                    onClick = { energyFilter = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                        item {
                            FilterChip(
                                selected = longDistanceOnly,
                                onClick = { longDistanceOnly = !longDistanceOnly },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Long-Distance") }
                            )
                        }
                    }
                }
            } else if (savedCount > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$plannedCount Planned",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "$completedCount Completed",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            if (filteredIdeas.isEmpty()) {
                item {
                    LovoraCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (mode == 1) "No bucket list dates saved yet" else "No dates match those filters",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (mode == 1) "Tap Save on any date idea to plan it together." else "Try clearing a filter chip to browse all ideas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredIdeas, key = { it.id }) { idea ->
                    LovoraCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = idea.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${idea.energyLevel.lowercase().replaceFirstChar { it.uppercase() }} energy",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (idea.isLongDistance) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = "LD",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(idea.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(idea.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))

                        if (mode == 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = idea.bucketStatus == "PLANNED",
                                    onClick = { onUpdateBucketItem(idea, "PLANNED", idea.targetDate) },
                                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Planned") }
                                )
                                FilterChip(
                                    selected = idea.bucketStatus == "COMPLETED",
                                    onClick = { onUpdateBucketItem(idea, "COMPLETED", idea.targetDate) },
                                    leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Completed") }
                                )
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { editingDateIdea = idea }) {
                                    Text(idea.targetDate.ifBlank { "Set date" })
                                }
                                IconButton(
                                    onClick = { onToggleSaveBucket(idea) },
                                    modifier = Modifier.testTag("remove_bucket_${idea.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkRemove,
                                        contentDescription = "Remove from bucket list",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = { onToggleSaveBucket(idea) },
                                modifier = Modifier.testTag("save_date_${idea.id}")
                            ) {
                                Icon(
                                    imageVector = if (idea.isSavedToBucket) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (idea.isSavedToBucket) "Saved to Bucket List" else "Save to Bucket List")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val editing = editingDateIdea
    if (editing != null) {
        var dateInput by remember(editing.id) { mutableStateOf(editing.targetDate) }
        AlertDialog(
            onDismissRequest = { editingDateIdea = null },
            title = { Text("Target Date") },
            text = {
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    placeholder = { Text("e.g., Jan 14 or Next Friday") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateBucketItem(editing, editing.bucketStatus, dateInput.trim())
                    editingDateIdea = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingDateIdea = null }) { Text("Cancel") }
            }
        )
    }
}
