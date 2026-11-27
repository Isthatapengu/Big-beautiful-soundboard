package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MicNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SentenceWordItem
import com.example.ui.theme.LocalCategoryPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SentenceStageDeck(
    sentenceItems: List<SentenceWordItem>,
    readyClipCount: Int,
    isPlayingSentence: Boolean,
    activePlayingSlotId: Long?,
    dragState: SoundboardDragState,
    onPlayOrStop: () -> Unit,
    onRandomizeSentence: () -> Unit,
    onResetClassic: () -> Unit,
    onClearSentence: () -> Unit,
    onTapSentenceItem: (SentenceWordItem) -> Unit,
    onRemoveSentenceSlot: (Long) -> Unit,
    onDragCompleted: (DragDropOutcome) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val stageBorderColor by animateColorAsState(
        targetValue = when {
            dragState.isHoveringStage -> MaterialTheme.colorScheme.primary
            isPlayingSentence -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "stageBorderColor"
    )
    val stageBgColor by animateColorAsState(
        targetValue = if (dragState.isHoveringStage) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        label = "stageBgColor"
    )

    // Keep slotBounds map clean when sentence shrinks
    DisposableEffect(sentenceItems.size) {
        val keysToRemove = dragState.slotBounds.keys.filter { it >= sentenceItems.size }
        keysToRemove.forEach { dragState.slotBounds.remove(it) }
        onDispose {}
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Deck Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stage_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (sentenceItems.isNotEmpty() && readyClipCount == sentenceItems.size) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = "$readyClipCount/${sentenceItems.size} clips",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sentenceItems.isNotEmpty() && readyClipCount == sentenceItems.size) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.stage_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onResetClassic,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reset_classic_sentence_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.action_reset_starter),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onClearSentence,
                    enabled = sentenceItems.isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("clear_sentence_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.action_clear_sentence),
                        tint = if (sentenceItems.isNotEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }
            }

            // Animated Drop-to-Remove Zone (appears when dragging a sentence tile)
            AnimatedVisibility(
                visible = dragState.isDraggingSentenceItem,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val removeBg by animateColorAsState(
                    targetValue = if (dragState.isHoveringRemoveZone) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    label = "removeZoneBg"
                )
                val removeFg by animateColorAsState(
                    targetValue = if (dragState.isHoveringRemoveZone) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    label = "removeZoneFg"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .onGloballyPositioned { coords ->
                            dragState.removeZoneBounds = coords.boundsInRoot()
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(removeBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = removeFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.drop_to_remove),
                        style = MaterialTheme.typography.labelMedium,
                        color = removeFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive Drop Stage Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .onGloballyPositioned { coords ->
                        dragState.stageBounds = coords.boundsInRoot()
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(stageBgColor)
                    .border(
                        width = if (dragState.isHoveringStage) 2.dp else 1.dp,
                        color = stageBorderColor,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(12.dp)
                    .testTag("sentence_stage_drop_zone")
            ) {
                if (sentenceItems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (dragState.isHoveringStage) {
                                stringResource(R.string.drop_to_insert)
                            } else {
                                stringResource(R.string.stage_empty_title)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (dragState.isHoveringStage) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.stage_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sentenceItems.forEachIndexed { index, item ->
                            val showBeamBefore = dragState.isHoveringStage &&
                                dragState.hoverInsertIndex == index

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (showBeamBefore) {
                                    InsertionBeam()
                                }

                                val isBeingDragged =
                                    (dragState.activePayload as? DragPayload.FromSentence)?.item?.slotId == item.slotId
                                val isActivePlaying = activePlayingSlotId == item.slotId

                                SentenceWordTile(
                                    item = item,
                                    index = index,
                                    isActivePlaying = isActivePlaying,
                                    isBeingDragged = isBeingDragged,
                                    sentenceCount = sentenceItems.size,
                                    dragState = dragState,
                                    onTap = { onTapSentenceItem(item) },
                                    onRemove = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRemoveSentenceSlot(item.slotId)
                                    },
                                    onDragCompleted = onDragCompleted
                                )

                                // Show trailing insertion beam after last element
                                if (index == sentenceItems.lastIndex &&
                                    dragState.isHoveringStage &&
                                    dragState.hoverInsertIndex == sentenceItems.size
                                ) {
                                    InsertionBeam()
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Playback & Randomize Deck Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlayOrStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("play_sentence_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlayingSentence) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isPlayingSentence) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp)
                ) {
                    Icon(
                        imageVector = if (isPlayingSentence) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPlayingSentence) {
                            stringResource(R.string.action_stop_playback)
                        } else {
                            stringResource(R.string.action_play_sentence)
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRandomizeSentence()
                    },
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("random_sentence_button"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_random_sentence),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun InsertionBeam() {
    Box(
        modifier = Modifier
            .width(4.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.primary)
    )
}

@Composable
private fun SentenceWordTile(
    item: SentenceWordItem,
    index: Int,
    isActivePlaying: Boolean,
    isBeingDragged: Boolean,
    sentenceCount: Int,
    dragState: SoundboardDragState,
    onTap: () -> Unit,
    onRemove: () -> Unit,
    onDragCompleted: (DragDropOutcome) -> Unit
) {
    val palette = LocalCategoryPalette.current.forCategory(item.word.category)
    val haptic = LocalHapticFeedback.current
    var tileRootPosition by remember { mutableStateOf(Offset.Zero) }

    val scale by animateFloatAsState(
        targetValue = when {
            isActivePlaying -> 1.08f
            isBeingDragged -> 0.94f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sentenceTileScale"
    )

    val containerColor = if (item.word.hasAudio) {
        palette.container
    } else {
        palette.containerSubtle
    }

    val borderColor = if (isActivePlaying) {
        palette.activeGlow
    } else {
        palette.border
    }

    Box(
        modifier = Modifier
            .scale(scale)
            .alpha(if (isBeingDragged) 0.3f else 1f)
            .onGloballyPositioned { coords ->
                tileRootPosition = coords.positionInRoot()
                dragState.slotBounds[index] = coords.boundsInRoot()
            }
            .pointerInput(item.slotId, index, sentenceCount) {
                detectDragGestures(
                    onDragStart = { localOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragState.startDrag(
                            payload = DragPayload.FromSentence(item = item, fromIndex = index),
                            initialRootOffset = tileRootPosition + localOffset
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
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .then(
                if (item.word.hasAudio || isActivePlaying) {
                    Modifier.border(
                        width = if (isActivePlaying) 2.5.dp else 1.5.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                } else {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = palette.accent.copy(alpha = 0.7f),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                }
            )
            .clickable(onClick = onTap)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("sentence_tile_${item.slotId}")
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = stringResource(R.string.cd_drag_handle, item.word.text),
                tint = palette.accent.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )

            Icon(
                imageVector = when {
                    isActivePlaying -> Icons.Rounded.GraphicEq
                    item.word.hasAudio -> Icons.Rounded.VolumeUp
                    else -> Icons.Rounded.MicNone
                },
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(16.dp)
            )

            Text(
                text = item.word.text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .testTag("remove_sentence_tile_${item.slotId}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_remove_word, item.word.text),
                    tint = palette.onContainer.copy(alpha = 0.72f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
