package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.WordCategory

// Light Studio Canvas & Ink
val StudioLightBackground = Color(0xFFFAF8F5)
val StudioLightSurface = Color(0xFFFFFFFF)
val StudioLightSurfaceVariant = Color(0xFFF1EEE9)
val StudioLightSurfaceHigh = Color(0xFFE9E4DC)
val StudioLightOutline = Color(0xFFD8D2C8)
val StudioLightOutlineVariant = Color(0xFFE7E2DA)
val StudioLightOnBackground = Color(0xFF17161F)
val StudioLightOnSurfaceVariant = Color(0xFF5A586B)

// Dark Studio Canvas & Ink
val StudioDarkBackground = Color(0xFF11121A)
val StudioDarkSurface = Color(0xFF1B1D28)
val StudioDarkSurfaceVariant = Color(0xFF252836)
val StudioDarkSurfaceHigh = Color(0xFF2F3345)
val StudioDarkOutline = Color(0xFF3E435A)
val StudioDarkOutlineVariant = Color(0xFF2D3142)
val StudioDarkOnBackground = Color(0xFFF5F4FA)
val StudioDarkOnSurfaceVariant = Color(0xFFB3B1C4)

// Primary Studio Deck Accent (Electric Indigo)
val DeckIndigoLight = Color(0xFF4F46E5)
val DeckIndigoLightContainer = Color(0xFFE0E7FF)
val DeckIndigoLightOnContainer = Color(0xFF1E1B4B)

val DeckIndigoDark = Color(0xFF818CF8)
val DeckIndigoDarkContainer = Color(0xFF2A2B5E)
val DeckIndigoDarkOnContainer = Color(0xFFE0E7FF)

// Danger / Recording Red
val RecordCrimsonLight = Color(0xFFDC2626)
val RecordCrimsonLightContainer = Color(0xFFFEE2E2)
val RecordCrimsonDark = Color(0xFFF87171)
val RecordCrimsonDarkContainer = Color(0xFF4C1D24)

@Immutable
data class CategoryColorSet(
    val accent: Color,
    val container: Color,
    val containerSubtle: Color,
    val onContainer: Color,
    val border: Color,
    val activeGlow: Color
)

@Immutable
data class CategoryPalette(
    val adjective: CategoryColorSet,
    val noun: CategoryColorSet,
    val verb: CategoryColorSet,
    val adverb: CategoryColorSet
) {
    fun forCategory(category: WordCategory): CategoryColorSet = when (category) {
        WordCategory.ADJECTIVE -> adjective
        WordCategory.NOUN -> noun
        WordCategory.VERB -> verb
        WordCategory.ADVERB -> adverb
    }
}

val LightCategoryPalette = CategoryPalette(
    adjective = CategoryColorSet(
        accent = Color(0xFFE11D48),
        container = Color(0xFFFFE4E8),
        containerSubtle = Color(0xFFFFF3F5),
        onContainer = Color(0xFF6B0F26),
        border = Color(0xFFFDA4AF),
        activeGlow = Color(0xFFFF2E63)
    ),
    noun = CategoryColorSet(
        accent = Color(0xFF2563EB),
        container = Color(0xFFDBEAFE),
        containerSubtle = Color(0xFFEFF6FF),
        onContainer = Color(0xFF132D6B),
        border = Color(0xFF93C5FD),
        activeGlow = Color(0xFF3B82F6)
    ),
    verb = CategoryColorSet(
        accent = Color(0xFFD97706),
        container = Color(0xFFFEF3C7),
        containerSubtle = Color(0xFFFFFBEB),
        onContainer = Color(0xFF6B3407),
        border = Color(0xFFFCD34D),
        activeGlow = Color(0xFFF59E0B)
    ),
    adverb = CategoryColorSet(
        accent = Color(0xFF7C3AED),
        container = Color(0xFFEDE9FE),
        containerSubtle = Color(0xFFF5F3FF),
        onContainer = Color(0xFF3A1678),
        border = Color(0xFFC4B5FD),
        activeGlow = Color(0xFF8B5CF6)
    )
)

val DarkCategoryPalette = CategoryPalette(
    adjective = CategoryColorSet(
        accent = Color(0xFFFB7185),
        container = Color(0xFF421827),
        containerSubtle = Color(0xFF2A141E),
        onContainer = Color(0xFFFFDCE2),
        border = Color(0xFF882946),
        activeGlow = Color(0xFFFF4D73)
    ),
    noun = CategoryColorSet(
        accent = Color(0xFF60A5FA),
        container = Color(0xFF172B4D),
        containerSubtle = Color(0xFF141E33),
        onContainer = Color(0xFFDBEAFE),
        border = Color(0xFF2B4E8A),
        activeGlow = Color(0xFF60A5FA)
    ),
    verb = CategoryColorSet(
        accent = Color(0xFFFBBF24),
        container = Color(0xFF3E2910),
        containerSubtle = Color(0xFF281C0E),
        onContainer = Color(0xFFFEF3C7),
        border = Color(0xFF7D521B),
        activeGlow = Color(0xFFFBBF24)
    ),
    adverb = CategoryColorSet(
        accent = Color(0xFFA78BFA),
        container = Color(0xFF2E1E54),
        containerSubtle = Color(0xFF1F1736),
        onContainer = Color(0xFFEDE9FE),
        border = Color(0xFF5B3EA1),
        activeGlow = Color(0xFFA78BFA)
    )
)
