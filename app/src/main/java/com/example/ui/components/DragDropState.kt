package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.data.SentenceWordItem
import com.example.data.WordEntryEntity
import kotlin.math.abs

sealed interface DragPayload {
    val word: WordEntryEntity

    data class FromBank(override val word: WordEntryEntity) : DragPayload
    data class FromSentence(
        val item: SentenceWordItem,
        val fromIndex: Int
    ) : DragPayload {
        override val word: WordEntryEntity get() = item.word
    }
}

sealed interface DragDropOutcome {
    data class InsertFromBank(val wordId: Long, val targetIndex: Int) : DragDropOutcome
    data class ReorderSentence(val fromIndex: Int, val toIndex: Int) : DragDropOutcome
    data class RemoveSentenceSlot(val slotId: Long) : DragDropOutcome
    data object Cancelled : DragDropOutcome
}

@Stable
class SoundboardDragState {
    var activePayload by mutableStateOf<DragPayload?>(null)
        private set

    var pointerInRoot by mutableStateOf(Offset.Zero)
        private set

    var stageBounds by mutableStateOf<Rect?>(null)
    var removeZoneBounds by mutableStateOf<Rect?>(null)
    val slotBounds = mutableStateMapOf<Int, Rect>()

    var hoverInsertIndex by mutableStateOf<Int?>(null)
        private set

    var isHoveringStage by mutableStateOf(false)
        private set

    var isHoveringRemoveZone by mutableStateOf(false)
        private set

    val isDragging: Boolean
        get() = activePayload != null

    val isDraggingSentenceItem: Boolean
        get() = activePayload is DragPayload.FromSentence

    fun startDrag(payload: DragPayload, initialRootOffset: Offset) {
        activePayload = payload
        pointerInRoot = initialRootOffset
        updateHoverTargets(initialRootOffset)
    }

    fun updateDrag(delta: Offset) {
        if (activePayload == null) return
        val next = pointerInRoot + delta
        pointerInRoot = next
        updateHoverTargets(next)
    }

    fun endDrag(sentenceCount: Int): DragDropOutcome {
        val payload = activePayload ?: return DragDropOutcome.Cancelled
        val removeHover = isHoveringRemoveZone
        val stageHover = isHoveringStage
        val targetSlot = hoverInsertIndex

        reset()

        return when (payload) {
            is DragPayload.FromBank -> {
                if (stageHover) {
                    val idx = (targetSlot ?: sentenceCount).coerceIn(0, sentenceCount)
                    DragDropOutcome.InsertFromBank(payload.word.id, idx)
                } else {
                    DragDropOutcome.Cancelled
                }
            }

            is DragPayload.FromSentence -> {
                when {
                    removeHover -> DragDropOutcome.RemoveSentenceSlot(payload.item.slotId)
                    targetSlot != null -> {
                        // Convert insertion boundary index (0..N) to final list index (0..N-1)
                        val adjustedTo = if (targetSlot > payload.fromIndex) {
                            (targetSlot - 1).coerceIn(0, (sentenceCount - 1).coerceAtLeast(0))
                        } else {
                            targetSlot.coerceIn(0, (sentenceCount - 1).coerceAtLeast(0))
                        }
                        if (adjustedTo != payload.fromIndex) {
                            DragDropOutcome.ReorderSentence(payload.fromIndex, adjustedTo)
                        } else {
                            DragDropOutcome.Cancelled
                        }
                    }

                    !stageHover && stageBounds != null -> {
                        // Dragging well below/outside the stage also lets users toss a tile off
                        val bounds = stageBounds!!
                        if (pointerInRoot.y > bounds.bottom + 96f || pointerInRoot.y < bounds.top - 96f) {
                            DragDropOutcome.RemoveSentenceSlot(payload.item.slotId)
                        } else {
                            DragDropOutcome.Cancelled
                        }
                    }

                    else -> DragDropOutcome.Cancelled
                }
            }
        }
    }

    fun cancelDrag() {
        reset()
    }

    private fun reset() {
        activePayload = null
        pointerInRoot = Offset.Zero
        hoverInsertIndex = null
        isHoveringStage = false
        isHoveringRemoveZone = false
    }

    private fun updateHoverTargets(point: Offset) {
        val removeRect = removeZoneBounds
        val payload = activePayload

        if (payload is DragPayload.FromSentence && removeRect != null && removeRect.inflate(18f).contains(point)) {
            isHoveringRemoveZone = true
            isHoveringStage = false
            hoverInsertIndex = null
            return
        } else {
            isHoveringRemoveZone = false
        }

        val stageRect = stageBounds
        val expandedStage = stageRect?.inflate(36f)
        if (expandedStage != null && expandedStage.contains(point)) {
            isHoveringStage = true
            hoverInsertIndex = computeInsertionIndex(point)
        } else {
            isHoveringStage = false
            hoverInsertIndex = null
        }
    }

    private fun computeInsertionIndex(point: Offset): Int {
        if (slotBounds.isEmpty()) return 0

        val sortedSlots = slotBounds.entries.sortedBy { it.key }
        // Group tiles visually by row using vertical overlap tolerance
        val rows = mutableListOf<MutableList<Map.Entry<Int, Rect>>>()
        for (entry in sortedSlots) {
            val matchingRow = rows.firstOrNull { row ->
                val ref = row.first().value
                abs(entry.value.center.y - ref.center.y) <= (ref.height * 0.65f)
            }
            if (matchingRow != null) {
                matchingRow.add(entry)
            } else {
                rows.add(mutableListOf(entry))
            }
        }

        // Pick closest row vertically to pointer.y
        val targetRow = rows.minByOrNull { row ->
            val avgY = row.map { it.value.center.y }.average().toFloat()
            abs(point.y - avgY)
        } ?: return sortedSlots.size

        // Within that row, find the first tile whose horizontal center is to the right of pointer.x
        for (entry in targetRow.sortedBy { it.key }) {
            if (point.x < entry.value.center.x) {
                return entry.key
            }
        }

        // Otherwise insert right after the last tile in that row
        return targetRow.maxOf { it.key } + 1
    }
}

@Composable
fun rememberSoundboardDragState(): SoundboardDragState {
    return remember { SoundboardDragState() }
}
