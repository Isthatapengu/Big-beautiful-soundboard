package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.WordCategory
import com.example.ui.components.DragDropOutcome
import com.example.ui.components.DragPayload
import com.example.ui.components.SentenceStageDeck
import com.example.ui.components.WordAudioStudioSheet
import com.example.ui.components.WordBankSection
import com.example.ui.components.rememberSoundboardDragState
import com.example.ui.theme.LocalCategoryPalette
import kotlin.math.roundToInt

@Composable
fun SoundboardScreen(
    viewModel: SoundboardViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dragState = rememberSoundboardDragState()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    // Stop active playback/recording cleanly if app moves to background
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.stopPlayback()
        if (uiState.recordingState.isRecording) {
            viewModel.cancelActiveRecording()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissMessage()
        }
    }

    val handleDragCompleted: (DragDropOutcome) -> Unit = { outcome ->
        when (outcome) {
            is DragDropOutcome.InsertFromBank -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.insertWordIntoSentence(outcome.wordId, outcome.targetIndex)
            }
            is DragDropOutcome.ReorderSentence -> {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.moveSentenceSlot(outcome.fromIndex, outcome.toIndex)
            }
            is DragDropOutcome.RemoveSentenceSlot -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.removeSentenceSlot(outcome.slotId)
            }
            DragDropOutcome.Cancelled -> Unit
        }
    }

    // Subtle atmospheric studio top wash
    val studioGradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(studioGradient)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                val isExpandedWidth = maxWidth >= 820.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    StudioTopHeader(
                        totalRecordedCount = uiState.allWords.count { it.hasAudio },
                        totalWordsCount = uiState.allWords.size,
                        modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
                    )

                    if (isExpandedWidth) {
                        // Tablet / Landscape Two-Pane Studio Layout
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            SentenceStageDeck(
                                sentenceItems = uiState.sentenceItems,
                                readyClipCount = uiState.readySentenceClipCount,
                                isPlayingSentence = uiState.isPlayingSentence,
                                activePlayingSlotId = uiState.activePlayingSlotId,
                                dragState = dragState,
                                onPlayOrStop = viewModel::toggleSentencePlayback,
                                onRandomizeSentence = viewModel::randomizeSentence,
                                onResetClassic = viewModel::resetClassicSentence,
                                onClearSentence = viewModel::clearSentence,
                                onTapSentenceItem = { item -> viewModel.previewWord(item.word) },
                                onRemoveSentenceSlot = viewModel::removeSentenceSlot,
                                onDragCompleted = handleDragCompleted,
                                modifier = Modifier.weight(0.45f)
                            )

                            WordBankSection(
                                allWordsCount = uiState.allWords.size,
                                filteredWords = uiState.filteredWords,
                                selectedCategory = uiState.selectedCategory,
                                categoryCounts = uiState.categoryCounts,
                                activePreviewWordId = uiState.activePreviewWordId,
                                sentenceCount = uiState.sentenceItems.size,
                                dragState = dragState,
                                onSelectCategory = viewModel::selectCategory,
                                onShuffleBank = viewModel::shuffleWordBank,
                                onAddNewWord = viewModel::openAddWordSheet,
                                onPadTap = viewModel::previewWord,
                                onQuickAddToSentence = { word -> viewModel.appendWordToSentence(word.id) },
                                onOpenWordStudio = { word -> viewModel.openWordStudio(word.id) },
                                onDragCompleted = handleDragCompleted,
                                modifier = Modifier
                                    .weight(0.55f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        // Compact Phone Vertical Studio Layout
                        SentenceStageDeck(
                            sentenceItems = uiState.sentenceItems,
                            readyClipCount = uiState.readySentenceClipCount,
                            isPlayingSentence = uiState.isPlayingSentence,
                            activePlayingSlotId = uiState.activePlayingSlotId,
                            dragState = dragState,
                            onPlayOrStop = viewModel::toggleSentencePlayback,
                            onRandomizeSentence = viewModel::randomizeSentence,
                            onResetClassic = viewModel::resetClassicSentence,
                            onClearSentence = viewModel::clearSentence,
                            onTapSentenceItem = { item -> viewModel.previewWord(item.word) },
                            onRemoveSentenceSlot = viewModel::removeSentenceSlot,
                            onDragCompleted = handleDragCompleted
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        WordBankSection(
                            allWordsCount = uiState.allWords.size,
                            filteredWords = uiState.filteredWords,
                            selectedCategory = uiState.selectedCategory,
                            categoryCounts = uiState.categoryCounts,
                            activePreviewWordId = uiState.activePreviewWordId,
                            sentenceCount = uiState.sentenceItems.size,
                            dragState = dragState,
                            onSelectCategory = viewModel::selectCategory,
                            onShuffleBank = viewModel::shuffleWordBank,
                            onAddNewWord = viewModel::openAddWordSheet,
                            onPadTap = viewModel::previewWord,
                            onQuickAddToSentence = { word -> viewModel.appendWordToSentence(word.id) },
                            onOpenWordStudio = { word -> viewModel.openWordStudio(word.id) },
                            onDragCompleted = handleDragCompleted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Top Z-Layer Floating Dragged Tile Overlay
        val activePayload = dragState.activePayload
        if (activePayload != null) {
            FloatingDragTileOverlay(
                payload = activePayload,
                pointerInRoot = dragState.pointerInRoot,
                isOverRemoveZone = dragState.isHoveringRemoveZone
            )
        }

        // Word Audio Studio / Add New Word Bottom Sheet
        val sheet = uiState.studioSheet
        if (sheet != null) {
            WordAudioStudioSheet(
                isAddMode = sheet.isAddMode,
                editingWord = uiState.editingWord,
                pendingDraft = sheet.pendingDraft,
                recordingState = uiState.recordingState,
                isPreviewPlaying = uiState.activePreviewWordId != null,
                defaultCategory = uiState.selectedCategory ?: WordCategory.ADJECTIVE,
                onDismiss = viewModel::closeStudioSheet,
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecordingAndAttach,
                onImportAudioUri = viewModel::importAudioUri,
                onPreviewClip = {
                    if (sheet.isAddMode) {
                        viewModel.previewPendingDraft()
                    } else {
                        uiState.editingWord?.let { viewModel.previewWord(it) }
                    }
                },
                onClearClip = viewModel::clearActiveClip,
                onSaveNewWord = viewModel::saveNewWord,
                onSaveEditedWord = viewModel::saveEditedWordMetadata,
                onDeleteWord = viewModel::deleteWord,
                onMicPermissionDenied = viewModel::notifyMicPermissionDenied
            )
        }
    }
}

@Composable
private fun StudioTopHeader(
    totalRecordedCount: Int,
    totalWordsCount: Int,
    modifier: Modifier = Modifier
) {
    val catPalette = LocalCategoryPalette.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Custom app icon emblem
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_art_1795801798327),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Mini 4-color legend dots representing Adjectives, Nouns, Verbs, Adverbs
                    listOf(
                        catPalette.adjective.accent,
                        catPalette.noun.accent,
                        catPalette.verb.accent,
                        catPalette.adverb.accent
                    ).forEach { dotColor ->
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "$totalRecordedCount of $totalWordsCount words recorded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingDragTileOverlay(
    payload: DragPayload,
    pointerInRoot: androidx.compose.ui.geometry.Offset,
    isOverRemoveZone: Boolean
) {
    val palette = LocalCategoryPalette.current.forCategory(payload.word.category)
    val density = LocalDensity.current

    // Offset slightly above finger so user clearly sees drop slot underneath
    val halfWidthPx = with(density) { 68.dp.toPx() }
    val liftYPx = with(density) { 46.dp.toPx() }

    val bgColor = if (isOverRemoveZone) {
        MaterialTheme.colorScheme.error
    } else {
        palette.container
    }
    val fgColor = if (isOverRemoveZone) {
        MaterialTheme.colorScheme.onError
    } else {
        palette.onContainer
    }
    val borderColor = if (isOverRemoveZone) {
        MaterialTheme.colorScheme.error
    } else {
        palette.accent
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(2.dp, borderColor),
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (pointerInRoot.x - halfWidthPx).roundToInt(),
                        y = (pointerInRoot.y - liftYPx).roundToInt()
                    )
                }
                .shadow(14.dp, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (isOverRemoveZone) fgColor else palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = payload.word.text,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = fgColor
                )
            }
        }
    }
}
