package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundboardDao {

    @Query("SELECT * FROM word_entries ORDER BY sortOrder ASC, id ASC")
    fun observeAllWords(): Flow<List<WordEntryEntity>>

    @Query("SELECT * FROM word_entries ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllWordsOnce(): List<WordEntryEntity>

    @Query("SELECT COUNT(*) FROM word_entries")
    suspend fun getWordCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM word_entries")
    suspend fun getMaxSortOrder(): Int

    @Query("SELECT * FROM word_entries WHERE id = :id")
    suspend fun getWordById(id: Long): WordEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWord(word: WordEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(words: List<WordEntryEntity>): List<Long>

    @Update
    suspend fun updateWord(word: WordEntryEntity)

    @Update
    suspend fun updateWords(words: List<WordEntryEntity>)

    @Query("DELETE FROM word_entries WHERE id = :id")
    suspend fun deleteWordById(id: Long)

    @Query("SELECT * FROM sentence_slots ORDER BY position ASC, id ASC")
    fun observeSentenceSlots(): Flow<List<SentenceSlotEntity>>

    @Query("SELECT * FROM sentence_slots ORDER BY position ASC, id ASC")
    suspend fun getSentenceSlotsOnce(): List<SentenceSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSentenceSlots(slots: List<SentenceSlotEntity>)

    @Query("DELETE FROM sentence_slots")
    suspend fun clearSentenceSlots()

    @Transaction
    suspend fun replaceSentenceWordIds(wordIds: List<Long>) {
        clearSentenceSlots()
        if (wordIds.isNotEmpty()) {
            val slots = wordIds.mapIndexed { index, wordId ->
                SentenceSlotEntity(wordId = wordId, position = index)
            }
            insertSentenceSlots(slots)
        }
    }
}
