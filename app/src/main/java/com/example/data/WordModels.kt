package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class WordCategory(val label: String, val shortBadge: String) {
    ADJECTIVE("Adjectives", "ADJ"),
    NOUN("Nouns", "NOUN"),
    VERB("Verbs", "VERB"),
    ADVERB("Adverbs", "ADV")
}

enum class AudioSourceType {
    NONE,
    RECORDED,
    IMPORTED
}

@Entity(tableName = "word_entries")
data class WordEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val category: WordCategory,
    val audioFileName: String? = null,
    val audioSource: AudioSourceType = AudioSourceType.NONE,
    val durationMs: Long = 0L,
    val sortOrder: Int = 0,
    val isStarter: Boolean = false
) {
    val hasAudio: Boolean
        get() = !audioFileName.isNullOrBlank() && audioSource != AudioSourceType.NONE
}

@Entity(
    tableName = "sentence_slots",
    foreignKeys = [
        ForeignKey(
            entity = WordEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["word_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["word_id"]), Index(value = ["position"])]
)
data class SentenceSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "word_id") val wordId: Long,
    val position: Int
)

data class SentenceWordItem(
    val slotId: Long,
    val position: Int,
    val word: WordEntryEntity
)

class SoundboardTypeConverters {
    @TypeConverter
    fun fromWordCategory(value: WordCategory): String = value.name

    @TypeConverter
    fun toWordCategory(value: String): WordCategory =
        runCatching { WordCategory.valueOf(value) }.getOrDefault(WordCategory.ADJECTIVE)

    @TypeConverter
    fun fromAudioSourceType(value: AudioSourceType): String = value.name

    @TypeConverter
    fun toAudioSourceType(value: String): AudioSourceType =
        runCatching { AudioSourceType.valueOf(value) }.getOrDefault(AudioSourceType.NONE)
}

object StarterWordSeeds {
    val classicSentenceTexts = listOf("Big", "Beautiful", "Bisexual", "Boys")

    fun createStarterWords(): List<WordEntryEntity> {
        val raw = listOf(
            // Adjectives (Rose-Coral)
            "Big" to WordCategory.ADJECTIVE,
            "Beautiful" to WordCategory.ADJECTIVE,
            "Bisexual" to WordCategory.ADJECTIVE,
            "Bodacious" to WordCategory.ADJECTIVE,
            "Bold" to WordCategory.ADJECTIVE,
            "Boisterous" to WordCategory.ADJECTIVE,
            "Bouncy" to WordCategory.ADJECTIVE,
            "Brilliant" to WordCategory.ADJECTIVE,
            "Bubbly" to WordCategory.ADJECTIVE,
            "Buff" to WordCategory.ADJECTIVE,
            "Brazen" to WordCategory.ADJECTIVE,
            "Breathtaking" to WordCategory.ADJECTIVE,
            "Bizarre" to WordCategory.ADJECTIVE,
            "Blazing" to WordCategory.ADJECTIVE,
            "Bashful" to WordCategory.ADJECTIVE,

            // Nouns (Electric Cobalt)
            "Boys" to WordCategory.NOUN,
            "Bros" to WordCategory.NOUN,
            "Baddies" to WordCategory.NOUN,
            "Beasts" to WordCategory.NOUN,
            "Bandits" to WordCategory.NOUN,
            "Buddies" to WordCategory.NOUN,
            "Bosses" to WordCategory.NOUN,
            "Buccaneers" to WordCategory.NOUN,
            "Ballers" to WordCategory.NOUN,
            "Baristas" to WordCategory.NOUN,

            // Verbs (Warm Tangerine-Amber)
            "Bouncing" to WordCategory.VERB,
            "Boogying" to WordCategory.VERB,
            "Balling" to WordCategory.VERB,
            "Brawling" to WordCategory.VERB,
            "Blasting" to WordCategory.VERB,
            "Bantering" to WordCategory.VERB,
            "Boasting" to WordCategory.VERB,
            "Baking" to WordCategory.VERB,

            // Adverbs & Extras (Vivid Violet)
            "Boldly" to WordCategory.ADVERB,
            "Brilliantly" to WordCategory.ADVERB,
            "Basically" to WordCategory.ADVERB,
            "Barely" to WordCategory.ADVERB,
            "Blissfully" to WordCategory.ADVERB,
            "Breathlessly" to WordCategory.ADVERB,
            "Beyond" to WordCategory.ADVERB,
            "By" to WordCategory.ADVERB
        )

        return raw.mapIndexed { index, (word, category) ->
            WordEntryEntity(
                text = word,
                category = category,
                sortOrder = index,
                isStarter = true
            )
        }
    }
}
