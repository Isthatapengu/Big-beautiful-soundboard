package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AudioSourceType
import com.example.data.WordCategory
import com.example.data.WordEntryEntity
import com.example.ui.PendingAudioDraft
import com.example.ui.RecordingState
import com.example.ui.formatDuration
import com.example.ui.theme.LocalCategoryPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordAudioStudioSheet(
    isAddMode: Boolean,
    editingWord: WordEntryEntity?,
    pendingDraft: PendingAudioDraft?,
    recordingState: RecordingState,
    isPreviewPlaying: Boolean,
    defaultCategory: WordCategory,
    onDismiss: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onImportAudioUri: (Uri) -> Unit,
    onPreviewClip: () -> Unit,
    onClearClip: () -> Unit,
    onSaveNewWord: (text: String, category: WordCategory, addToSentence: Boolean) -> Unit,
    onSaveEditedWord: (wordId: Long, text: String, category: WordCategory) -> Unit,
    onDeleteWord: (wordId: Long) -> Unit,
    onMicPermissionDenied: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var wordText by remember(editingWord?.id, isAddMode) {
        mutableStateOf(editingWord?.text.orEmpty())
    }
    var selectedCategory by remember(editingWord?.id, isAddMode) {
        mutableStateOf(editingWord?.category ?: defaultCategory)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onMicPermissionDenied()
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportAudioUri(uri)
        }
    }

    val currentAudioSource = if (isAddMode) {
        pendingDraft?.sourceType ?: AudioSourceType.NONE
    } else {
        editingWord?.audioSource ?: AudioSourceType.NONE
    }
    val currentDurationMs = if (isAddMode) {
        pendingDraft?.durationMs ?: 0L
    } else {
        editingWord?.durationMs ?: 0L
    }
    val hasClip = currentAudioSource != AudioSourceType.NONE

    val catPalette = LocalCategoryPalette.current.forCategory(selectedCategory)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(catPalette.accent)
                    )
                    Text(
                        text = if (isAddMode) {
                            stringResource(R.string.add_word_sheet_title)
                        } else {
                            stringResource(R.string.studio_sheet_title)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!isAddMode && editingWord != null) {
                    IconButton(
                        onClick = { onDeleteWord(editingWord.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_word_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete_word),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Word Text Field
            OutlinedTextField(
                value = wordText,
                onValueChange = { wordText = it },
                label = { Text(stringResource(R.string.word_text_label)) },
                placeholder = { Text(stringResource(R.string.word_text_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("word_text_input")
            )

            // Color Category Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.category_section_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WordCategory.entries.forEach { category ->
                        val palette = LocalCategoryPalette.current.forCategory(category)
                        val isSelected = selectedCategory == category
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) palette.container else MaterialTheme.colorScheme.surfaceVariant,
                            label = "catChipBg"
                        )
                        Surface(
                            onClick = { selectedCategory = category },
                            shape = RoundedCornerShape(12.dp),
                            color = chipBg,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) palette.accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sheet_category_${category.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = category.shortBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) palette.onContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Audio Recording & MP3 Import Studio Panel
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (recordingState.isRecording) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                } else {
                    catPalette.containerSubtle
                },
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (recordingState.isRecording) {
                        MaterialTheme.colorScheme.error
                    } else {
                        catPalette.border
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.audio_section_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                recordingState.isRecording -> "REC ${formatDuration(recordingState.elapsedMs)}"
                                currentAudioSource == AudioSourceType.RECORDED -> "Mic · ${formatDuration(currentDurationMs)}"
                                currentAudioSource == AudioSourceType.IMPORTED -> "MP3 · ${formatDuration(currentDurationMs)}"
                                else -> "No audio yet"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (recordingState.isRecording) {
                                MaterialTheme.colorScheme.error
                            } else {
                                catPalette.accent
                            }
                        )
                    }

                    // Live Waveform / Status Visualizer
                    AudioWaveformMeter(
                        isRecording = recordingState.isRecording,
                        hasClip = hasClip,
                        amplitudeHistory = recordingState.amplitudeHistory,
                        accentColor = if (recordingState.isRecording) {
                            MaterialTheme.colorScheme.error
                        } else {
                            catPalette.accent
                        },
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )

                    // Record Mic & Import MP3 Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (recordingState.isRecording) {
                                    onStopRecording()
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        onStartRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("record_mic_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (recordingState.isRecording) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    catPalette.accent
                                },
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (recordingState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (recordingState.isRecording) {
                                    stringResource(R.string.action_stop_recording)
                                } else {
                                    stringResource(R.string.action_record)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                audioPickerLauncher.launch(arrayOf("audio/*"))
                            },
                            enabled = !recordingState.isRecording,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_mp3_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_import_audio),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Preview & Clear Clip Row when a clip exists
                    if (hasClip && !recordingState.isRecording) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPreviewClip,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("preview_clip_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPreviewPlaying) {
                                        stringResource(R.string.action_stop_playback)
                                    } else {
                                        stringResource(R.string.action_preview_clip)
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = onClearClip,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("clear_clip_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.action_remove_audio),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Save Actions
            if (isAddMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveNewWord(wordText, selectedCategory, false) },
                        enabled = wordText.isNotBlank() && !recordingState.isRecording,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_word_to_bank_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(text = stringResource(R.string.action_save_word))
                    }

                    Button(
                        onClick = { onSaveNewWord(wordText, selectedCategory, true) },
                        enabled = wordText.isNotBlank() && !recordingState.isRecording,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_and_add_to_stage_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(text = "Save & Add")
                    }
                }
            } else if (editingWord != null) {
                Button(
                    onClick = { onSaveEditedWord(editingWord.id, wordText, selectedCategory) },
                    enabled = wordText.isNotBlank() && !recordingState.isRecording,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_edited_word_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(text = stringResource(R.string.action_done))
                }
            }
        }
    }
}

@Composable
private fun AudioWaveformMeter(
    isRecording: Boolean,
    hasClip: Boolean,
    amplitudeHistory: List<Float>,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val staticReadyBars = remember {
        listOf(
            0.22f, 0.45f, 0.72f, 0.55f, 0.88f, 0.64f, 0.92f, 0.48f,
            0.76f, 0.58f, 0.85f, 0.42f, 0.68f, 0.90f, 0.52f, 0.36f,
            0.62f, 0.80f, 0.46f, 0.70f, 0.54f, 0.32f, 0.44f, 0.24f
        )
    }

    Canvas(modifier = modifier) {
        val barCount = 24
        val gap = 5.dp.toPx()
        val totalGaps = gap * (barCount - 1)
        val barWidth = ((size.width - totalGaps) / barCount).coerceAtLeast(3.dp.toPx())
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normalized = when {
                isRecording -> {
                    val offsetIdx = amplitudeHistory.size - barCount + i
                    if (offsetIdx in amplitudeHistory.indices) {
                        amplitudeHistory[offsetIdx].coerceIn(0.12f, 1f)
                    } else {
                        0.12f
                    }
                }
                hasClip -> staticReadyBars[i % staticReadyBars.size]
                else -> 0.14f
            }

            val barHeight = (size.height * normalized).coerceAtLeast(6.dp.toPx())
            val left = i * (barWidth + gap)
            val top = centerY - barHeight / 2f

            drawRoundRect(
                color = if (isRecording || hasClip) accentColor else trackColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
