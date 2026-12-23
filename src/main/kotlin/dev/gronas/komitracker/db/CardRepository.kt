package dev.gronas.komitracker.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

private fun ResultRow.toOwnedCopy() = OwnedCopy(
    id = this[OwnedCopies.id].value,
    cardId = this[OwnedCopies.cardId].value,
    lang = this[OwnedCopies.lang],
    variant = this[OwnedCopies.variant],
    quantity = this[OwnedCopies.quantity],
    condition = this[OwnedCopies.condition],
    pricePaidNok = this[OwnedCopies.pricePaidNok],
    acquiredDate = this[OwnedCopies.acquiredDate],
    notes = this[OwnedCopies.notes],
)

private fun ResultRow.toCardVersionInfo() = CardVersionInfo(
    id = this[CardVersions.id].value,
    cardId = this[CardVersions.cardId].value,
    lang = this[CardVersions.lang],
    apiId = this[CardVersions.apiId],
    localId = this[CardVersions.localId],
    name = this[CardVersions.name],
    rarity = this[CardVersions.rarity],
    setName = this[CardVersions.setName],
    imagePath = this[CardVersions.imagePath],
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
