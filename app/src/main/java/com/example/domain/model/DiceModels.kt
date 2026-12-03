package com.example.domain.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class DieType(val sides: Int, val label: String) {
    D4(4, "d4"),
    D6(6, "d6"),
    D8(8, "d8"),
    D10(10, "d10"),
    D12(12, "d12"),
    D20(20, "d20"),
    D100(100, "d100");

    val expectedMean: Double
        get() = (sides + 1) / 2.0

    val standardDeviation: Double
        get() = kotlin.math.sqrt((sides * sides - 1) / 12.0)

    companion object {
        fun fromSides(sides: Int): DieType = entries.firstOrNull { it.sides == sides } ?: D6
    }
}

enum class WeightBiasMode(val label: String, val summary: String) {
    BALANCED("Balanced", "Uniform probability across every face"),
    HIGH_TILT("High Tilt", "Shifts weight toward upper face values"),
    LOW_TILT("Low Tilt", "Shifts weight toward lower face values"),
    EXTREMES("Edge Extremes", "Favors minimum and maximum faces"),
    CENTER_HEAVY("Center Heavy", "Clusters outcomes near the midpoint");

    companion object {
        fun fromName(name: String): WeightBiasMode =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

data class DieWeightProfile(
    val dieType: DieType,
    val massMultiplier: Float = 1.0f,
    val biasMode: WeightBiasMode = WeightBiasMode.BALANCED,
    val biasStrength: Float = 0.0f
) {
    val massLabel: String
        get() = when {
            massMultiplier < 0.75f -> "Feather"
            massMultiplier < 1.15f -> "Standard"
            massMultiplier < 1.55f -> "Weighted"
            else -> "Heavy Lead"
        }
}

enum class DiceSkin(
    val displayName: String,
    val facePrimary: Color,
    val faceSecondary: Color,
    val bevelColor: Color,
    val inkColor: Color,
    val maxAccentColor: Color
) {
    OBSIDIAN_BRASS(
        displayName = "Obsidian Brass",
        facePrimary = Color(0xFF232934),
        faceSecondary = Color(0xFF151922),
        bevelColor = Color(0xFFD4A853),
        inkColor = Color(0xFFF3D285),
        maxAccentColor = Color(0xFFFBBF24)
    ),
    IVORY_BONE(
        displayName = "Mineral Bone",
        facePrimary = Color(0xFFD5DADF),
        faceSecondary = Color(0xFFAEB7C0),
        bevelColor = Color(0xFF7B8794),
        inkColor = Color(0xFF171E26),
        maxAccentColor = Color(0xFFD97706)
    ),
    CRIMSON_AMBER(
        displayName = "Crimson Resin",
        facePrimary = Color(0xFF7A1C24),
        faceSecondary = Color(0xFF470D14),
        bevelColor = Color(0xFFF59E0B),
        inkColor = Color(0xFFFDE68A),
        maxAccentColor = Color(0xFFFBBF24)
    ),
    COBALT_STEEL(
        displayName = "Cobalt Steel",
        facePrimary = Color(0xFF1D4378),
        faceSecondary = Color(0xFF112645),
        bevelColor = Color(0xFF7DD3FC),
        inkColor = Color(0xFFF0F9FF),
        maxAccentColor = Color(0xFF38BDF8)
    ),
    EMERALD_JADE(
        displayName = "Carved Jade",
        facePrimary = Color(0xFF14533C),
        faceSecondary = Color(0xFF0A3123),
        bevelColor = Color(0xFF6EE7B7),
        inkColor = Color(0xFFECFDF5),
        maxAccentColor = Color(0xFF34D399)
    ),
    FORGED_COPPER(
        displayName = "Forged Copper",
        facePrimary = Color(0xFF9C5233),
        faceSecondary = Color(0xFF5D2B17),
        bevelColor = Color(0xFFE7A977),
        inkColor = Color(0xFFFFEDD5),
        maxAccentColor = Color(0xFFFB923C)
    );

    companion object {
        fun fromName(name: String): DiceSkin = entries.firstOrNull { it.name == name } ?: OBSIDIAN_BRASS
    }
}

enum class DiceFaceFont(val displayName: String, val subtitle: String) {
    CINZEL("Cinzel", "Carved tabletop serif numerals"),
    SPACE_GROTESK("Space Grotesk", "Clean geometric display numerals"),
    JETBRAINS_MONO("JetBrains Mono", "Tabular precision monospace"),
    ORBITRON("Orbitron", "Angular tactical numerals"),
    BEBAS_NEUE("Bebas Neue", "Bold condensed high contrast");

    companion object {
        fun fromName(name: String): DiceFaceFont =
            entries.firstOrNull { it.name == name } ?: CINZEL
    }
}

enum class TabletopTheme(
    val displayName: String,
    @DrawableRes val textureRes: Int?,
    val backgroundBase: Color,
    val surfaceContainer: Color,
    val surfaceElevated: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val onSurfacePrimary: Color,
    val onSurfaceMuted: Color,
    val borderColor: Color
) {
    SLATE_FELT(
        displayName = "Slate Felt",
        textureRes = R.drawable.img_tabletop_felt,
        backgroundBase = Color(0xFF12151B),
        surfaceContainer = Color(0xFF1B2029),
        surfaceElevated = Color(0xFF242B37),
        primaryAccent = Color(0xFFF59E0B),
        secondaryAccent = Color(0xFF38BDF8),
        onSurfacePrimary = Color(0xFFF1F5F9),
        onSurfaceMuted = Color(0xFF94A3B8),
        borderColor = Color(0xFF334155)
    ),
    MIDNIGHT_MAHOGANY(
        displayName = "Dark Mahogany",
        textureRes = R.drawable.img_tabletop_wood,
        backgroundBase = Color(0xFF1A1210),
        surfaceContainer = Color(0xFF261B18),
        surfaceElevated = Color(0xFF332420),
        primaryAccent = Color(0xFFE07A5F),
        secondaryAccent = Color(0xFFE9C46A),
        onSurfacePrimary = Color(0xFFF8ECE7),
        onSurfaceMuted = Color(0xFFBFA69D),
        borderColor = Color(0xFF4B362F)
    ),
    EMERALD_BAIZE(
        displayName = "Emerald Baize",
        textureRes = R.drawable.img_tabletop_baize,
        backgroundBase = Color(0xFF0B1F17),
        surfaceContainer = Color(0xFF122C21),
        surfaceElevated = Color(0xFF193B2D),
        primaryAccent = Color(0xFFD4AF37),
        secondaryAccent = Color(0xFF34D399),
        onSurfacePrimary = Color(0xFFECFDF5),
        onSurfaceMuted = Color(0xFF93C5B1),
        borderColor = Color(0xFF285543)
    ),
    COBALT_FOUNDRY(
        displayName = "Cobalt Foundry",
        textureRes = null,
        backgroundBase = Color(0xFF0B1324),
        surfaceContainer = Color(0xFF131E36),
        surfaceElevated = Color(0xFF1B2A4A),
        primaryAccent = Color(0xFF2DD4BF),
        secondaryAccent = Color(0xFF60A5FA),
        onSurfacePrimary = Color(0xFFF1F5F9),
        onSurfaceMuted = Color(0xFF93A8C7),
        borderColor = Color(0xFF2A3E68)
    );

    companion object {
        fun fromName(name: String): TabletopTheme =
            entries.firstOrNull { it.name == name } ?: SLATE_FELT
    }
}

enum class CancelCorner(val displayName: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right");

    companion object {
        fun fromName(name: String): CancelCorner =
            entries.firstOrNull { it.name == name } ?: TOP_RIGHT
    }
}

data class UserSettings(
    val selectedSkin: DiceSkin = DiceSkin.OBSIDIAN_BRASS,
    val selectedFaceFont: DiceFaceFont = DiceFaceFont.CINZEL,
    val selectedTheme: TabletopTheme = TabletopTheme.SLATE_FELT,
    val physicsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val narratorEnabled: Boolean = true,
    val cancelCorner: CancelCorner = CancelCorner.TOP_RIGHT,
    val isStackMode: Boolean = false
)

data class DieRollOutcome(
    val dieType: DieType,
    val value: Int
)

data class SessionStats(
    val totalCasts: Int = 0,
    val totalDiceRolled: Int = 0,
    val cumulativeTotal: Int = 0,
    val cumulativeExpected: Double = 0.0,
    val averageDeviation: Double = 0.0,
    val luckIndex: Double = 0.0, // average z-score across session casts
    val highestTotal: Int? = null,
    val lowestTotal: Int? = null,
    val lowStreak: Int = 0,
    val highStreak: Int = 0,
    val criticalMaxCount: Int = 0,
    val criticalMinCount: Int = 0
)
