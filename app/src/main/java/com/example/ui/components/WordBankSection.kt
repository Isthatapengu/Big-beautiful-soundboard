package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicNone
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioSourceType
import com.example.data.WordCategory
import com.example.data.WordEntryEntity
import com.example.ui.formatDuration
import com.example.ui.theme.LocalCategoryPalette

@Composable
fun WordBankSection(
    allWordsCount: Int,
    filteredWords: List<WordEntryEntity>,
    selectedCategory: WordCategory?,
    categoryCounts: Map<WordCategory, Int>,
    activePreviewWordId: Long?,
    sentenceCount: Int,
    dragState: SoundboardDragState,
    onSelectCategory: (WordCategory?) -> Unit,
    onShuffleBank: () -> Unit,
    onAddNewWord: () -> Unit,
    onPadTap: (WordEntryEntity) -> Unit,
    onQuickAddToSentence: (WordEntryEntity) -> Unit,
    onOpenWordStudio: (WordEntryEntity) -> Unit,
    onDragCompleted: (DragDropOutcome) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxSize()) {
        // Bank Header + Shuffle + New Word
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.bank_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Hold & drag onto stage · tap to play or record",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShuffleBank()
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("shuffle_word_bank_button"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.action_shuffle_bank),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Button(
                onClick = onAddNewWord,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_new_word_button"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onBackground,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.action_add_word),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Color-Coded Part-of-Speech Tabs
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("category_tabs_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            item(key = "tab_all") {
                CategoryFilterTab(
                    label = stringResource(R.string.tab_all),
                    count = allWordsCount,
                    dotColor = MaterialTheme.colorScheme.primary,
                    selected = selectedCategory == null,
                    selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                    selectedContent = MaterialTheme.colorScheme.onPrimaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectCategory(null) },
                    testTag = "category_tab_all"
                )
            }

            items(WordCategory.entries, key = { it.name }) { category ->
                val catPalette = LocalCategoryPalette.current.forCategory(category)
                CategoryFilterTab(
                    label = category.label,
                    count = categoryCounts[category] ?: 0,
                    dotColor = catPalette.accent,
                    selected = selectedCategory == category,
                    selectedContainer = catPalette.container,
                    selectedContent = catPalette.onContainer,
                    borderColor = catPalette.accent,
                    onClick = { onSelectCategory(category) },
                    testTag = "category_tab_${category.name.lowercase()}"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Soundboard Word Pad Grid
        if (filteredWords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No words in this tab yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap + New Word to record or import one!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("word_bank_grid"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(
                    items = filteredWords,
                    key = { it.id }
                ) { word ->
                    val isDraggingThis =
                        (dragState.activePayload as? DragPayload.FromBank)?.word?.id == word.id
                    WordBankPadCard(
                        word = word,
                        isPreviewPlaying = activePreviewWordId == word.id,
                        isBeingDragged = isDraggingThis,
                        sentenceCount = sentenceCount,
                        dragState = dragState,
                        onTapPad = { onPadTap(word) },
                        onQuickAdd = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickAddToSentence(word)
                        },
                        onEditAudio = { onOpenWordStudio(word) },
                        onDragCompleted = onDragCompleted,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterTab(
    label: String,
    count: Int,
    dotColor: Color,
    selected: Boolean,
    selectedContainer: Color,
    selectedContent: Color,
    borderColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainer else MaterialTheme.colorScheme.surface,
        label = "tabBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContent else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabContent"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) borderColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun WordBankPadCard(
    word: WordEntryEntity,
    isPreviewPlaying: Boolean,
    isBeingDragged: Boolean,
    sentenceCount: Int,
    dragState: SoundboardDragState,
    onTapPad: () -> Unit,
    onQuickAdd: () -> Unit,
    onEditAudio: () -> Unit,
    onDragCompleted: (DragDropOutcome) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCategoryPalette.current.forCategory(word.category)
    val haptic = LocalHapticFeedback.current
    var cardRootPosition by remember { mutableStateOf(Offset.Zero) }

    val scale by animateFloatAsState(
        targetValue = when {
            isPreviewPlaying -> 1.04f
            isBeingDragged -> 0.94f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "padScale"
    )

    val cardBg = if (word.hasAudio) palette.container else MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .alpha(if (isBeingDragged) 0.35f else 1f)
            .onGloballyPositioned { coords ->
                cardRootPosition = coords.positionInRoot()
            }
            .pointerInput(word.id, sentenceCount) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragState.startDrag(
                            payload = DragPayload.FromBank(word),
                            initialRootOffset = cardRootPosition + localOffset
                        )
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragState.updateDrag(dragAmount)
                    },
                    onDragEnd = {
                        val outcome = dragState.endDrag(sentenceCount)
                        onDragCompleted(outcome)
                    },
                    onDragCancel = {
                        dragState.cancelDrag()
                    }
                )
            }
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .then(
                if (word.hasAudio || isPreviewPlaying) {
                    Modifier.border(
                        width = if (isPreviewPlaying) 2.5.dp else 1.5.dp,
                        color = if (isPreviewPlaying) palette.activeGlow else palette.border,
                        shape = RoundedCornerShape(18.dp)
                    )
                } else {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = palette.accent.copy(alpha = 0.55f),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                            style = Stroke(
                                width = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                        )
                    }
                }
            )
            .clickable(onClick = onTapPad)
            .testTag("word_bank_pad_${word.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Top Meta Row: Part of speech badge + Audio status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = palette.accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = word.category.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val statusIcon = when {
                        isPreviewPlaying -> Icons.Rounded.GraphicEq
                        word.audioSource == AudioSourceType.RECORDED -> Icons.Rounded.Mic
                        word.audioSource == AudioSourceType.IMPORTED -> Icons.Rounded.AudioFile
                        else -> Icons.Rounded.MicNone
                    }
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = if (word.hasAudio) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when (word.audioSource) {
                            AudioSourceType.RECORDED -> formatDuration(word.durationMs)
                            AudioSourceType.IMPORTED -> "MP3 · ${formatDuration(word.durationMs)}"
                            AudioSourceType.NONE -> stringResource(R.string.badge_needs_audio)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (word.hasAudio) {
                            palette.onContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Word Label + Drag indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = word.text,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (word.hasAudio) palette.onContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = stringResource(R.string.cd_drag_handle, word.text),
                    tint = palette.accent.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Row: Record/MP3 Studio button + Quick Add (+) button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onEditAudio,
                    shape = RoundedCornerShape(10.dp),
                    color = if (word.hasAudio) {
                        palette.accent.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("edit_word_audio_${word.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (word.hasAudio) Icons.Rounded.Tune else Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_edit_word_audio, word.text),
                            tint = if (word.hasAudio) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (word.hasAudio) "Edit" else "Record",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (word.hasAudio) palette.onContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    onClick = onQuickAdd,
                    shape = CircleShape,
                    color = palette.accent,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("quick_add_word_${word.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_to_sentence, word.text),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
