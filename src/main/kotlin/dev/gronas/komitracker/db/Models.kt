package dev.gronas.komitracker.db

import kotlinx.serialization.Serializable

data class CardTile(
    val cardId: Int,
    val owned: Boolean,
    val jpOnly: Boolean,
    val lang: String,
    val name: String,
    val rarity: String?,
    val localId: String,
    val setName: String,
    val releaseDate: String?,
    val imagePath: String?,
)

@Serializable
data class CardStats(
    val totalCount: Int,
    val ownedCount: Int,
    val ownedEn: Int,
    val ownedJp: Int,
    val totalEn: Int,
    val totalJp: Int,
    val totalCopies: Int = 0,
    val moneySpentNok: Int = 0,
    val totalValue: Double = 0.0,
    val ownedValue: Double = 0.0,
    val missingValue: Double = 0.0,
    val byRarity: List<RarityStat>,
) {
    val missing = totalCount - ownedCount
    val ownedPercent: Double = if (totalCount == 0) 0.0 else ownedCount * 100.0 / totalCount
    val missingPercent: Double = 100.0 - ownedPercent
}

@Serializable
data class RarityStat(
    val rarity: String,
    val owned: Int,
    val total: Int,
)

@Serializable
enum class CardCondition(val label: String) {
    NM("Near Mint"),
    LP("Lightly Played"),
    MP("Moderately Played"),
    HP("Heavily Played"),
    DMG("Damaged");

    companion object {
        fun fromString(value: String?): CardCondition? = 
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class CardSort { DATE_ASC, DATE_DESC, NAME }

enum class OwnedFilter { ALL, OWNED, MISSING }

data class CardFilter(
    val query: String? = null,
    val owned: OwnedFilter = OwnedFilter.ALL,
    val lang: String? = null,
    val condition: CardCondition? = null,
    val sort: CardSort = CardSort.DATE_DESC,
)

@Serializable
data class OwnedCopy(
    val id: Int,
    val cardId: Int,
    val lang: String,
    val variant: String,
    val quantity: Int,
    val condition: CardCondition?,
    val pricePaidNok: Int?,
    val acquiredDate: String?,
    val notes: String?,
)

@Serializable
data class OwnedCopyInput(
    val lang: String,
    val variant: String = "normal",
    val quantity: Int = 1,
    val condition: CardCondition? = null,
    val pricePaidNok: Int? = null,
    val acquiredDate: String? = null,
    val notes: String? = null,
)

@Serializable
data class CardVersionInfo(
    val id: Int,
    val cardId: Int,
    val lang: String,
    val apiId: String?,
    val localId: String,
    val name: String,
    val rarity: String?,
    val setName: String,
    val description: String? = null,
    val variants: List<String> = emptyList(),
    val imagePath: String?,
)

@Serializable
data class CardVersionInput(
    val lang: String,
    val localId: String,
    val name: String,
    val setName: String,
    val rarity: String? = null,
    val description: String? = null,
    val variants: List<String> = emptyList(),
    val imagePath: String? = null,
    val apiId: String? = null,
)

data class CardDetail(
    val tile: CardTile,
    val dexId: Int?,
    val category: String?,
    val hp: Int?,
    val types: List<String>,
    val stage: String?,
    val evolveFrom: String?,
    val trainerType: String?,
    val energyType: String?,
    val description: String?,
    val availableVariants: List<String>,
    val versions: List<CardVersionInfo>,
    val copies: List<OwnedCopy>,
)

internal fun langPriority(lang: String) = when (lang.lowercase()) {
    "en" -> 0
    "ja" -> 1
    "zh" -> 2
    else -> 3
}

internal fun pickDisplayedVersion(
    versions: List<CardVersionInfo>,
    ownedLangs: Set<String>,
): CardVersionInfo? {
    val normalizedOwned = ownedLangs.map { it.lowercase() }.toSet()
    val ownedMatch = versions
        .filter { it.lang.lowercase() in normalizedOwned }
        .minByOrNull { langPriority(it.lang) }

    return ownedMatch ?: versions.minByOrNull { langPriority(it.lang) }
}
