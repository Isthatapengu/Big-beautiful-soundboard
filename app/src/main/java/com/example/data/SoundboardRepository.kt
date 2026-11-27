package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.random.Random

class SoundboardRepository(
    private val dao: SoundboardDao
) {
    val allWords: Flow<List<WordEntryEntity>> = dao.observeAllWords()

    val sentenceItems: Flow<List<SentenceWordItem>> = combine(
        dao.observeSentenceSlots(),
        dao.observeAllWords()
    ) { slots, words ->
        val wordMap = words.associateBy { it.id }
        slots.mapNotNull { slot ->
            val word = wordMap[slot.wordId] ?: return@mapNotNull null
            SentenceWordItem(
                slotId = slot.id,
                position = slot.position,
                word = word
            )
        }
    }

    suspend fun ensureSeeded() {
        if (dao.getWordCount() == 0) {
            val starterWords = StarterWordSeeds.createStarterWords()
            val insertedIds = dao.insertWords(starterWords)
            val textToId = starterWords.zip(insertedIds).associate { (word, id) ->
                word.text.lowercase() to id
            }
            val classicIds = StarterWordSeeds.classicSentenceTexts.mapNotNull { text ->
                textToId[text.lowercase()]
            }
            dao.replaceSentenceWordIds(classicIds)
        }
    }

    suspend fun resetToClassicSentence() {
        val all = dao.getAllWordsOnce()
        val byLower = all.associateBy { it.text.lowercase() }
        val targetIds = mutableListOf<Long>()

        for (classicWord in StarterWordSeeds.classicSentenceTexts) {
            val existing = byLower[classicWord.lowercase()]
            if (existing != null) {
                targetIds.add(existing.id)
            } else {
                val category = if (classicWord.equals("Boys", ignoreCase = true)) {
                    WordCategory.NOUN
                } else {
                    WordCategory.ADJECTIVE
                }
                val nextOrder = dao.getMaxSortOrder() + 1
                val newId = dao.insertWord(
                    WordEntryEntity(
                        text = classicWord,
                        category = category,
                        sortOrder = nextOrder,
                        isStarter = true
                    )
                )
                targetIds.add(newId)
            }
        }
        dao.replaceSentenceWordIds(targetIds)
    }

    suspend fun insertWordIntoSentence(wordId: Long, index: Int?) {
        val current = dao.getSentenceSlotsOnce().map { it.wordId }.toMutableList()
        val clamped = if (index == null) current.size else index.coerceIn(0, current.size)
        current.add(clamped, wordId)
        dao.replaceSentenceWordIds(current)
    }

    suspend fun moveSentenceSlot(fromIndex: Int, toIndex: Int) {
        val current = dao.getSentenceSlotsOnce().map { it.wordId }.toMutableList()
        if (fromIndex !in current.indices) return
        val clampedTo = toIndex.coerceIn(0, current.lastIndex)
        if (fromIndex == clampedTo) return
        val moved = current.removeAt(fromIndex)
        current.add(clampedTo, moved)
        dao.replaceSentenceWordIds(current)
    }

    suspend fun removeSentenceSlot(slotId: Long) {
        val remaining = dao.getSentenceSlotsOnce()
            .filterNot { it.id == slotId }
            .map { it.wordId }
        dao.replaceSentenceWordIds(remaining)
    }

    suspend fun clearSentence() {
        dao.clearSentenceSlots()
    }

    suspend fun randomizeSentence() {
        val words = dao.getAllWordsOnce()
        if (words.isEmpty()) return

        // Prefer a playful grammatical rhythm:
        // [optional adverb] + 2..3 adjectives + [optional verb] + 1 noun
        // When the user has recorded/imported clips on 2+ words, weight them higher for instant fun!
        val adjectives = words.filter { it.category == WordCategory.ADJECTIVE }
        val nouns = words.filter { it.category == WordCategory.NOUN }
        val verbs = words.filter { it.category == WordCategory.VERB }
        val adverbs = words.filter { it.category == WordCategory.ADVERB }

        fun pickWeightedDistinct(pool: List<WordEntryEntity>, count: Int): List<WordEntryEntity> {
            if (pool.isEmpty() || count <= 0) return emptyList()
            val withAudio = pool.filter { it.hasAudio }.shuffled()
            val withoutAudio = pool.filterNot { it.hasAudio }.shuffled()
            // Bias slightly toward recorded words when available while still mixing in fresh words
            val blended = if (withAudio.isNotEmpty() && Random.nextFloat() < 0.7f) {
                (withAudio.take((count + 1) / 2) + withoutAudio + withAudio.drop((count + 1) / 2))
                    .distinctBy { it.id }
            } else {
                pool.shuffled()
            }
            return blended.take(count)
        }

        val chosen = mutableListOf<WordEntryEntity>()

        // 35% chance to open with an adverb (e.g., "Basically Big Bodacious Boys")
        if (adverbs.isNotEmpty() && Random.nextFloat() < 0.35f) {
            chosen.addAll(pickWeightedDistinct(adverbs, 1))
        }

        val adjCount = if (chosen.isEmpty()) Random.nextInt(2, 4) else Random.nextInt(2, 3)
        chosen.addAll(pickWeightedDistinct(adjectives, adjCount))

        // 30% chance to toss a verb before or after the noun
        val includeVerb = verbs.isNotEmpty() && Random.nextFloat() < 0.30f
        val verbBeforeNoun = Random.nextBoolean()

        if (includeVerb && verbBeforeNoun) {
            chosen.addAll(pickWeightedDistinct(verbs, 1))
        }

        if (nouns.isNotEmpty()) {
            chosen.addAll(pickWeightedDistinct(nouns, 1))
        }

        if (includeVerb && !verbBeforeNoun) {
            chosen.addAll(pickWeightedDistinct(verbs, 1))
        }

        val finalSelection = if (chosen.size >= 2) {
            chosen
        } else {
            words.shuffled().take(minOf(4, words.size))
        }

        dao.replaceSentenceWordIds(finalSelection.map { it.id })
    }

    suspend fun shuffleWordBank() {
        val words = dao.getAllWordsOnce()
        if (words.size <= 1) return
        val shuffled = words.shuffled().mapIndexed { index, entity ->
            entity.copy(sortOrder = index)
        }
        dao.updateWords(shuffled)
    }

    suspend fun addWord(
        text: String,
        category: WordCategory,
        audioFileName: String? = null,
        audioSource: AudioSourceType = AudioSourceType.NONE,
        durationMs: Long = 0L
    ): Long {
        val nextSortOrder = dao.getMaxSortOrder() + 1
        return dao.insertWord(
            WordEntryEntity(
                text = text.trim(),
                category = category,
                audioFileName = audioFileName,
                audioSource = audioSource,
                durationMs = durationMs,
                sortOrder = nextSortOrder,
                isStarter = false
            )
        )
    }

    suspend fun updateWord(word: WordEntryEntity) {
        dao.updateWord(word)
    }

    suspend fun updateWordAudio(
        wordId: Long,
        audioFileName: String?,
        audioSource: AudioSourceType,
        durationMs: Long
    ): String? {
        val existing = dao.getWordById(wordId) ?: return null
        val oldFileName = existing.audioFileName
        dao.updateWord(
            existing.copy(
                audioFileName = audioFileName,
                audioSource = audioSource,
                durationMs = durationMs
            )
        )
        return if (oldFileName != audioFileName) oldFileName else null
    }

    suspend fun deleteWord(wordId: Long): String? {
        val existing = dao.getWordById(wordId) ?: return null
        dao.deleteWordById(wordId)
        return existing.audioFileName
    }
}
