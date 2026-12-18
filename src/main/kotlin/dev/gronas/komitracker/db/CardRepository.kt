package dev.gronas.komitracker.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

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
    val imagePath: String?
)

@Serializable
data class CardStats(
    val totalCount: Int,
    val ownedCount: Int,
    val ownedEn: Int,
    val ownedJp: Int,
    val totalEn: Int,
    val totalJp: Int,
    val totalValue: Double = 0.0,
    val ownedValue: Double = 0.0,
    val missingValue: Double = 0.0
) {
    val missing = totalCount - ownedCount
    val ownedPercent: Double = if (totalCount == 0) 0.0 else ownedCount * 100.0 / totalCount
    val missingPercent: Double = 100.0 - ownedPercent
}

enum class CardSort { DATE_ASC, DATE_DESC, NAME }

private fun ResultRow.toCardTile() = CardTile(
    cardId = this[Cards.id].value,
    owned = this[Cards.owned],
    jpOnly = this[Cards.jpOnly],
    lang = this[CardVersions.lang],
    name = this[Cards.canonicalName],
    rarity = this[CardVersions.rarity],
    localId = this[CardVersions.localId],
    setName = this[CardVersions.setName],
    releaseDate = this[Cards.releaseDate],
    imagePath = this[CardVersions.imagePath]
)

class CardRepository(private val db: Database) {
    private suspend fun <T> dbQuery(block: () -> T): T =
        withContext(Dispatchers.IO) { transaction(db) { block() } }

    suspend fun insertIfMissing(
        apiId: String,
        lang: String,
        localId: String,
        name: String,
        setName: String,
        rarity: String? = null,
        imagePath: String?,
        releaseDate: String? = null,
        canonicalName: String = name,
        jpOnly: Boolean = false
    ) = dbQuery {
        val exists = !CardVersions
            .selectAll()
            .where { CardVersions.apiId eq apiId }
            .empty()

        if (exists) return@dbQuery

        val newCardId = Cards.insertAndGetId {
            it[this.canonicalName] = canonicalName
            it[this.releaseDate] = releaseDate
            it[this.jpOnly] = jpOnly
            it[selectedLang] = lang
        }

        CardVersions.insert {
            it[cardId] = newCardId
            it[this.lang] = lang
            it[this.apiId] = apiId
            it[this.localId] = localId
            it[this.name] = name
            it[this.rarity] = rarity
            it[this.setName] = setName
            it[this.imagePath] = imagePath
        }
    }

    suspend fun getAllCards(sort: CardSort = CardSort.DATE_DESC): List<CardTile> = dbQuery {
        val order = when (sort) {
            CardSort.DATE_ASC -> arrayOf(
                Cards.releaseDate to SortOrder.ASC_NULLS_LAST,
                CardVersions.localId to SortOrder.ASC_NULLS_LAST
            )

            CardSort.DATE_DESC -> arrayOf(
                Cards.releaseDate to SortOrder.DESC_NULLS_LAST,
                CardVersions.localId to SortOrder.DESC_NULLS_LAST
            )

            CardSort.NAME -> arrayOf(
                Cards.canonicalName to SortOrder.ASC
            )
        }

        (Cards innerJoin CardVersions)
            .selectAll()
            .where { CardVersions.lang eq Cards.selectedLang }
            .orderBy(*order)
            .map { it.toCardTile() }
    }

    suspend fun toggleOwned(cardId: Int): CardTile? = dbQuery {
        val current = Cards
            .selectAll()
            .where { Cards.id eq cardId }
            .singleOrNull() ?: return@dbQuery null

        val newOwned = !current[Cards.owned]
        Cards.update({ Cards.id eq cardId }) {
            it[owned] = newOwned
        }

        (Cards innerJoin CardVersions)
            .selectAll()
            .where { (Cards.id eq cardId) and (CardVersions.lang eq Cards.selectedLang) }
            .singleOrNull()
            ?.toCardTile()
    }

    suspend fun getStats(): CardStats = dbQuery {
        val countCol = Cards.id.count()
        val counts = Cards
            .select(Cards.selectedLang, Cards.owned, countCol)
            .groupBy(Cards.selectedLang, Cards.owned)
            .associate { (it[Cards.selectedLang] to it[Cards.owned]) to it[countCol].toInt() }

        val ownedEn = counts["en" to true] ?: 0
        val ownedJa = counts["ja" to true] ?: 0
        val totalEn = ownedEn + (counts["en" to false] ?: 0)
        val totalJa = ownedJa + (counts["ja" to false] ?: 0)

        CardStats(
            totalCount = counts.values.sum(),
            ownedCount = counts.filterKeys { (_, owned) -> owned }.values.sum(),
            ownedEn = ownedEn,
            ownedJp = ownedJa,
            totalEn = totalEn,
            totalJp = totalJa,
        )
    }
}
