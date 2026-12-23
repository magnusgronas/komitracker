package dev.gronas.komitracker.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.like
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.core.or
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
    val missingValue: Double = 0.0,
    val byRarity: List<RarityStat>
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

enum class CardSort { DATE_ASC, DATE_DESC, NAME }

enum class OwnedFilter { ALL, OWNED, MISSING }

data class CardFilter(
    val query: String? = null,
    val owned: OwnedFilter = OwnedFilter.ALL,
    val lang: String? = null,
    val sort: CardSort = CardSort.DATE_DESC
)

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

    suspend fun getAllCards(filter: CardFilter = CardFilter()): List<CardTile> = dbQuery {

        val query = (Cards innerJoin CardVersions)
            .selectAll()
            .where { CardVersions.lang eq Cards.selectedLang }

        when (filter.owned) {
            OwnedFilter.OWNED -> query.andWhere { Cards.owned eq true }
            OwnedFilter.MISSING -> query.andWhere { Cards.owned eq false }
            OwnedFilter.ALL -> {}
        }

        if (!filter.lang.isNullOrBlank()) {
            query.andWhere { Cards.selectedLang eq filter.lang }
        }

        if (!filter.query.isNullOrBlank()) {
            val pattern = "%${filter.query.trim().lowercase()}%"
            query.andWhere {
                (Cards.canonicalName.lowerCase() like pattern) or (CardVersions.setName.lowerCase() like pattern) or (CardVersions.localId like pattern)
            }
        }

        val order = when (filter.sort) {
            CardSort.DATE_ASC -> arrayOf(
                Cards.releaseDate to SortOrder.ASC_NULLS_LAST,
                CardVersions.localId to SortOrder.ASC_NULLS_LAST,
            )

            CardSort.DATE_DESC -> arrayOf(
                Cards.releaseDate to SortOrder.DESC_NULLS_LAST,
                CardVersions.localId to SortOrder.DESC_NULLS_LAST,
            )

            CardSort.NAME -> arrayOf(
                Cards.canonicalName to SortOrder.ASC,
            )
        }

        query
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
        val rows = (Cards innerJoin CardVersions)
            .select(Cards.selectedLang, Cards.owned, CardVersions.rarity)
            .where { CardVersions.lang eq Cards.selectedLang }
            .map { Triple(it[Cards.selectedLang], it[Cards.owned], it[CardVersions.rarity]) }

        val byRarity = rows
            .filter { (_, _, rarity) -> !rarity.isNullOrBlank() && rarity != "None" }
            .groupBy { (_, _, rarity) ->
                rarity!!
            }
            .map { (rarity, items) ->
                RarityStat(
                    rarity,
                    owned = items.count { (_, owned, _) -> owned },
                    total = items.size
                )
            }
            .sortedByDescending { it.total }


        CardStats(
            totalCount = rows.size,
            ownedCount = rows.count { (_, owned, _) -> owned },
            ownedEn = rows.count { (lang, owned, _) -> lang == "en" && owned },
            ownedJp = rows.count { (lang, owned, _) -> lang == "ja" && owned },
            totalEn = rows.count { (lang, _, _) -> lang == "en" },
            totalJp = rows.count { (lang, _, _) -> lang == "ja" },
            byRarity = byRarity
        )
    }

    suspend fun getLanguages(): List<String> = dbQuery { 
        Cards
            .select(Cards.selectedLang)
            .withDistinct()
            .orderBy(Cards.selectedLang to SortOrder.ASC)
            .map { it[Cards.selectedLang] }
    }
}
