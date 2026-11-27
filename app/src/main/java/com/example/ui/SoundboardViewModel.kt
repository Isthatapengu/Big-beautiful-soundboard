package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioClipManager
import com.example.data.AudioSourceType
import com.example.data.SentenceWordItem
import com.example.data.SoundboardDatabase
import com.example.data.SoundboardRepository
import com.example.data.WordCategory
import com.example.data.WordEntryEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PendingAudioDraft(
    val fileName: String,
    val sourceType: AudioSourceType,
    val durationMs: Long
)

data class StudioSheetState(
    val editingWordId: Long? = null,
    val isAddMode: Boolean = false,
    val pendingDraft: PendingAudioDraft? = null
)

data class RecordingState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitude: Float = 0f,
    val amplitudeHistory: List<Float> = emptyList()
)

data class SoundboardUiState(
    val allWords: List<WordEntryEntity> = emptyList(),
    val filteredWords: List<WordEntryEntity> = emptyList(),
    val sentenceItems: List<SentenceWordItem> = emptyList(),
    val selectedCategory: WordCategory? = null, // null = All
    val categoryCounts: Map<WordCategory, Int> = emptyMap(),
    val isPlayingSentence: Boolean = false,
    val activePlayingSlotId: Long? = null,
    val activePreviewWordId: Long? = null,
    val recordingState: RecordingState = RecordingState(),
    val studioSheet: StudioSheetState? = null,
    val snackbarMessage: String? = null
) {
    val editingWord: WordEntryEntity?
        get() = studioSheet?.editingWordId?.let { id -> allWords.firstOrNull { it.id == id } }

    val readySentenceClipCount: Int
        get() = sentenceItems.count { it.word.hasAudio }
}

private data class InternalUiState(
    val selectedCategory: WordCategory? = null,
    val isPlayingSentence: Boolean = false,
    val activePlayingSlotId: Long? = null,
    val activePreviewWordId: Long? = null,
    val recordingState: RecordingState = RecordingState(),
    val studioSheet: StudioSheetState? = null,
    val snackbarMessage: String? = null
)

class SoundboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SoundboardRepository(
        SoundboardDatabase.getInstance(application).soundboardDao()
    )
    private val audioManager = AudioClipManager(application)

    private val internalState = MutableStateFlow(InternalUiState())

    private var playbackJob: Job? = null
    private var recordingTickerJob: Job? = null

    val uiState: StateFlow<SoundboardUiState> = combine(
        repository.allWords,
        repository.sentenceItems,
        internalState
    ) { words, sentence, ui ->
        val filtered = if (ui.selectedCategory == null) {
            words
        } else {
            words.filter { it.category == ui.selectedCategory }
        }
        val counts = WordCategory.entries.associateWith { cat ->
            words.count { it.category == cat }
        }
        SoundboardUiState(
            allWords = words,
            filteredWords = filtered,
            sentenceItems = sentence,
            selectedCategory = ui.selectedCategory,
            categoryCounts = counts,
            isPlayingSentence = ui.isPlayingSentence,
            activePlayingSlotId = ui.activePlayingSlotId,
            activePreviewWordId = ui.activePreviewWordId,
            recordingState = ui.recordingState,
            studioSheet = ui.studioSheet,
            snackbarMessage = ui.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SoundboardUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectCategory(category: WordCategory?) {
        internalState.update { it.copy(selectedCategory = category) }
    }

    fun insertWordIntoSentence(wordId: Long, index: Int?) {
        stopPlayback()
        viewModelScope.launch {
            repository.insertWordIntoSentence(wordId, index)
        }
    }

    fun appendWordToSentence(wordId: Long) {
        insertWordIntoSentence(wordId, null)
    }

    fun moveSentenceSlot(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        stopPlayback()
        viewModelScope.launch {
            repository.moveSentenceSlot(fromIndex, toIndex)
        }
    }

    fun removeSentenceSlot(slotId: Long) {
        stopPlayback()
        viewModelScope.launch {
            repository.removeSentenceSlot(slotId)
        }
    }

    fun clearSentence() {
        stopPlayback()
        viewModelScope.launch {
            repository.clearSentence()
        }
    }

    fun resetClassicSentence() {
        stopPlayback()
        viewModelScope.launch {
            repository.resetToClassicSentence()
        }
    }

    fun randomizeSentence() {
        stopPlayback()
        viewModelScope.launch {
            repository.randomizeSentence()
        }
    }

    fun shuffleWordBank() {
        viewModelScope.launch {
            repository.shuffleWordBank()
        }
    }

    fun toggleSentencePlayback() {
        if (internalState.value.isPlayingSentence) {
            stopPlayback()
            return
        }

        val items = uiState.value.sentenceItems
        if (items.isEmpty()) {
            showMessage("Add some B-words to the stage first!")
            return
        }

        val playableItems = items.mapNotNull { item ->
            val fileName = item.word.audioFileName
            if (item.word.hasAudio && fileName != null && audioManager.getClipFile(fileName) != null) {
                item.slotId to fileName
            } else {
                null
            }
        }

        if (playableItems.isEmpty()) {
            showMessage("No words in this sentence have audio clips yet. Tap any word to record or import an MP3!")
            return
        }

        val missingCount = items.size - playableItems.size
        if (missingCount > 0) {
            showMessage("Playing ${playableItems.size}/${items.size} clips (skipped $missingCount without audio).")
        }

        stopPlayback()
        playbackJob = viewModelScope.launch {
            internalState.update {
                it.copy(
                    isPlayingSentence = true,
                    activePlayingSlotId = null,
                    activePreviewWordId = null
                )
            }
            val result = audioManager.playSequence(playableItems) { slotId ->
                internalState.update { it.copy(activePlayingSlotId = slotId) }
            }
            if (result.isFailure) {
                showMessage(result.exceptionOrNull()?.message ?: "Could not play audio clip.")
            }
            internalState.update {
                it.copy(
                    isPlayingSentence = false,
                    activePlayingSlotId = null
                )
            }
        }
    }

    fun previewWord(word: WordEntryEntity) {
        val fileName = word.audioFileName
        if (!word.hasAudio || fileName == null || audioManager.getClipFile(fileName) == null) {
            openWordStudio(word.id)
            return
        }

        if (internalState.value.activePreviewWordId == word.id) {
            stopPlayback()
            return
        }

        stopPlayback()
        playbackJob = viewModelScope.launch {
            internalState.update {
                it.copy(
                    isPlayingSentence = false,
                    activePlayingSlotId = null,
                    activePreviewWordId = word.id
                )
            }
            val result = audioManager.playSingleClip(fileName)
            if (result.isFailure) {
                showMessage(result.exceptionOrNull()?.message ?: "Could not preview clip.")
            }
            internalState.update { it.copy(activePreviewWordId = null) }
        }
    }

    fun previewPendingDraft() {
        val draft = internalState.value.studioSheet?.pendingDraft ?: return
        stopPlayback()
        playbackJob = viewModelScope.launch {
            internalState.update {
                it.copy(
                    isPlayingSentence = false,
                    activePlayingSlotId = null,
                    activePreviewWordId = -1L
                )
            }
            val result = audioManager.playSingleClip(draft.fileName)
            if (result.isFailure) {
                showMessage(result.exceptionOrNull()?.message ?: "Could not preview clip.")
            }
            internalState.update { it.copy(activePreviewWordId = null) }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        audioManager.stopPlayback()
        internalState.update {
            it.copy(
                isPlayingSentence = false,
                activePlayingSlotId = null,
                activePreviewWordId = null
            )
        }
    }

    fun openWordStudio(wordId: Long) {
        stopPlayback()
        internalState.update {
            it.copy(studioSheet = StudioSheetState(editingWordId = wordId, isAddMode = false))
        }
    }

    fun openAddWordSheet() {
        stopPlayback()
        internalState.update {
            it.copy(studioSheet = StudioSheetState(editingWordId = null, isAddMode = true))
        }
    }

    fun closeStudioSheet() {
        cancelActiveRecording()
        stopPlayback()
        val orphanDraft = internalState.value.studioSheet?.pendingDraft
        if (orphanDraft != null) {
            audioManager.deleteClipFile(orphanDraft.fileName)
        }
        internalState.update { it.copy(studioSheet = null) }
    }

    fun startRecording() {
        stopPlayback()
        val startResult = audioManager.startRecording()
        if (startResult.isFailure) {
            showMessage(startResult.exceptionOrNull()?.message ?: "Could not start microphone recording.")
            return
        }

        val startTime = System.currentTimeMillis()
        internalState.update {
            it.copy(
                recordingState = RecordingState(
                    isRecording = true,
                    elapsedMs = 0L,
                    amplitude = 0.05f,
                    amplitudeHistory = listOf(0.05f)
                )
            )
        }

        recordingTickerJob?.cancel()
        recordingTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(65L)
                val amp = audioManager.getNormalizedAmplitude()
                val elapsed = System.currentTimeMillis() - startTime
                internalState.update { current ->
                    val updatedHistory = (current.recordingState.amplitudeHistory + amp).takeLast(32)
                    current.copy(
                        recordingState = current.recordingState.copy(
                            elapsedMs = elapsed,
                            amplitude = amp,
                            amplitudeHistory = updatedHistory
                        )
                    )
                }
            }
        }
    }

    fun stopRecordingAndAttach() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null

        viewModelScope.launch {
            val result = audioManager.stopRecording()
            internalState.update { it.copy(recordingState = RecordingState()) }

            result.onSuccess { clip ->
                val sheet = internalState.value.studioSheet
                if (sheet == null) {
                    audioManager.deleteClipFile(clip.fileName)
                    return@onSuccess
                }

                if (sheet.isAddMode) {
                    sheet.pendingDraft?.let { audioManager.deleteClipFile(it.fileName) }
                    internalState.update { state ->
                        state.copy(
                            studioSheet = state.studioSheet?.copy(
                                pendingDraft = PendingAudioDraft(
                                    fileName = clip.fileName,
                                    sourceType = AudioSourceType.RECORDED,
                                    durationMs = clip.durationMs
                                )
                            )
                        )
                    }
                    showMessage("Voice clip recorded (${formatDuration(clip.durationMs)})!")
                } else if (sheet.editingWordId != null) {
                    val oldFile = repository.updateWordAudio(
                        wordId = sheet.editingWordId,
                        audioFileName = clip.fileName,
                        audioSource = AudioSourceType.RECORDED,
                        durationMs = clip.durationMs
                    )
                    audioManager.deleteClipFile(oldFile)
                    showMessage("Saved recording (${formatDuration(clip.durationMs)})!")
                }
            }.onFailure { err ->
                showMessage(err.message ?: "Recording failed. Please try again.")
            }
        }
    }

    fun cancelActiveRecording() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        audioManager.cancelRecording()
        internalState.update { it.copy(recordingState = RecordingState()) }
    }

    fun importAudioUri(uri: Uri) {
        cancelActiveRecording()
        stopPlayback()
        viewModelScope.launch {
            val result = audioManager.importAudioUri(uri)
            result.onSuccess { clip ->
                val sheet = internalState.value.studioSheet
                if (sheet == null) {
                    audioManager.deleteClipFile(clip.fileName)
                    return@onSuccess
                }

                if (sheet.isAddMode) {
                    sheet.pendingDraft?.let { audioManager.deleteClipFile(it.fileName) }
                    internalState.update { state ->
                        state.copy(
                            studioSheet = state.studioSheet?.copy(
                                pendingDraft = PendingAudioDraft(
                                    fileName = clip.fileName,
                                    sourceType = AudioSourceType.IMPORTED,
                                    durationMs = clip.durationMs
                                )
                            )
                        )
                    }
                    showMessage("Imported audio clip (${formatDuration(clip.durationMs)})!")
                } else if (sheet.editingWordId != null) {
                    val oldFile = repository.updateWordAudio(
                        wordId = sheet.editingWordId,
                        audioFileName = clip.fileName,
                        audioSource = AudioSourceType.IMPORTED,
                        durationMs = clip.durationMs
                    )
                    audioManager.deleteClipFile(oldFile)
                    showMessage("Imported audio clip (${formatDuration(clip.durationMs)})!")
                }
            }.onFailure { err ->
                showMessage(err.message ?: "Could not import audio file.")
            }
        }
    }

    fun clearActiveClip() {
        stopPlayback()
        val sheet = internalState.value.studioSheet ?: return
        if (sheet.isAddMode) {
            sheet.pendingDraft?.let { audioManager.deleteClipFile(it.fileName) }
            internalState.update { state ->
                state.copy(studioSheet = state.studioSheet?.copy(pendingDraft = null))
            }
        } else if (sheet.editingWordId != null) {
            viewModelScope.launch {
                val oldFile = repository.updateWordAudio(
                    wordId = sheet.editingWordId,
                    audioFileName = null,
                    audioSource = AudioSourceType.NONE,
                    durationMs = 0L
                )
                audioManager.deleteClipFile(oldFile)
                showMessage("Audio clip removed.")
            }
        }
    }

    fun saveNewWord(rawText: String, category: WordCategory, alsoAddToSentence: Boolean = false) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) {
            showMessage("Enter a word before saving.")
            return
        }
        cancelActiveRecording()
        stopPlayback()
        val draft = internalState.value.studioSheet?.pendingDraft

        viewModelScope.launch {
            val newWordId = repository.addWord(
                text = cleaned,
                category = category,
                audioFileName = draft?.fileName,
                audioSource = draft?.sourceType ?: AudioSourceType.NONE,
                durationMs = draft?.durationMs ?: 0L
            )
            if (alsoAddToSentence) {
                repository.insertWordIntoSentence(newWordId, null)
            }
            internalState.update { it.copy(studioSheet = null) }
            showMessage("Added \"$cleaned\" to ${category.label}!")
        }
    }

    fun saveEditedWordMetadata(wordId: Long, rawText: String, category: WordCategory) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) {
            showMessage("Word cannot be empty.")
            return
        }
        val existing = uiState.value.allWords.firstOrNull { it.id == wordId } ?: return
        viewModelScope.launch {
            repository.updateWord(existing.copy(text = cleaned, category = category))
            internalState.update { it.copy(studioSheet = null) }
        }
    }

    fun deleteWord(wordId: Long) {
        cancelActiveRecording()
        stopPlayback()
        viewModelScope.launch {
            val oldFile = repository.deleteWord(wordId)
            audioManager.deleteClipFile(oldFile)
            internalState.update { it.copy(studioSheet = null) }
            showMessage("Word deleted.")
        }
    }

    fun notifyMicPermissionDenied() {
        showMessage("Microphone permission denied. You can still import MP3 clips or grant mic access in Settings.")
    }

    fun dismissMessage() {
        internalState.update { it.copy(snackbarMessage = null) }
    }

    private fun showMessage(message: String) {
        internalState.update { it.copy(snackbarMessage = message) }
    }

    override fun onCleared() {
        super.onCleared()
        recordingTickerJob?.cancel()
        playbackJob?.cancel()
        audioManager.releaseAll()
    }
}

fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "0.0s"
    val tenths = (durationMs / 100L).coerceAtLeast(1L)
    val seconds = tenths / 10L
    val frac = tenths % 10L
    return "${seconds}.${frac}s"
}
