package dev.gronas.komitracker.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDate

private fun ResultRow.toOwnedCopy() = OwnedCopy(
    id = this[OwnedCopies.id].value,
    cardId = this[OwnedCopies.cardId].value,
    lang = this[OwnedCopies.lang],
    variant = this[OwnedCopies.variant],
    quantity = this[OwnedCopies.quantity],
    condition = CardCondition.fromString(this[OwnedCopies.condition]),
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
    description = this[CardVersions.description],
    variants = this[CardVersions.variants].splitCsv(),
    imagePath = this[CardVersions.imagePath],
)

private fun String?.cleanOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

private fun List<String>.toCsvOrNull(): String? =
    mapNotNull { it.cleanOrNull() }.takeIf { it.isNotEmpty() }?.joinToString(",")

private fun String?.splitCsv(): List<String> =
    this?.split(",")?.mapNotNull { it.cleanOrNull() } ?: emptyList()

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
        jpOnly: Boolean = false,
        dexId: Int? = null,
        category: String? = null,
        hp: Int? = null,
        types: List<String> = emptyList(),
        stage: String? = null,
        evolveFrom: String? = null,
        trainerType: String? = null,
        energyType: String? = null,
        description: String? = null,
        variants: List<String> = emptyList(),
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
            it[this.dexId] = dexId
            it[this.category] = category.cleanOrNull()
            it[this.hp] = hp
            it[this.types] = types.toCsvOrNull()
            it[this.stage] = stage.cleanOrNull()
            it[this.evolveFrom] = evolveFrom.cleanOrNull()
            it[this.trainerType] = trainerType.cleanOrNull()
            it[this.energyType] = energyType.cleanOrNull()
        }

        CardVersions.insert {
            it[cardId] = newCardId
            it[this.lang] = lang
            it[this.apiId] = apiId
            it[this.localId] = localId
            it[this.name] = name
            it[this.rarity] = rarity
            it[this.setName] = setName
            it[this.description] = description.cleanOrNull()
            it[this.variants] = variants.toCsvOrNull()
            it[this.imagePath] = imagePath
        }
    }

    private fun loadAllTiles(): List<CardTile> {
        val versionsByCard = CardVersions
            .selectAll()
            .map { it.toCardVersionInfo() }
            .groupBy { it.cardId }

        val ownedLangsByCard = OwnedCopies
            .select(OwnedCopies.cardId, OwnedCopies.lang)
            .where { OwnedCopies.quantity greater 0 }
            .groupBy(
                keySelector = { it[OwnedCopies.cardId].value },
                valueTransform = { it[OwnedCopies.lang] }
            )

        return Cards.selectAll().mapNotNull { row ->
            val cardId = row[Cards.id].value
            val versions = versionsByCard[cardId].orEmpty()
            val ownedLangs = ownedLangsByCard[cardId]?.toSet().orEmpty()
            val displayed = pickDisplayedVersion(versions, ownedLangs) ?: return@mapNotNull null

            CardTile(
                cardId = cardId,
                owned = ownedLangs.isNotEmpty(),
                jpOnly = row[Cards.jpOnly],
                lang = displayed.lang,
                name = row[Cards.canonicalName],
                rarity = displayed.rarity,
                localId = displayed.localId,
                apiId = displayed.apiId,
                setName = displayed.setName,
                releaseDate = row[Cards.releaseDate],
                imagePath = displayed.imagePath
            )
        }
    }

    private fun loadCardTile(cardId: Int): CardTile? {
        val row = Cards
            .selectAll()
            .where { Cards.id eq cardId }
            .singleOrNull() ?: return null

        val versions = CardVersions
            .selectAll()
            .where { CardVersions.cardId eq cardId }
            .map { it.toCardVersionInfo() }

        val ownedLangs = OwnedCopies
            .select(OwnedCopies.lang)
            .where { (OwnedCopies.cardId eq cardId) and (OwnedCopies.quantity greater 0) }
            .map { it[OwnedCopies.lang] }
            .toSet()

        val displayed = pickDisplayedVersion(versions, ownedLangs) ?: return null

        return CardTile(
            cardId = cardId,
            owned = ownedLangs.isNotEmpty(),
            jpOnly = row[Cards.jpOnly],
            lang = displayed.lang,
            name = row[Cards.canonicalName],
            rarity = displayed.rarity,
            localId = displayed.localId,
            apiId = displayed.apiId,
            setName = displayed.setName,
            releaseDate = row[Cards.releaseDate],
            imagePath = displayed.imagePath,
        )
    }

    suspend fun getAllCards(filter: CardFilter = CardFilter()): List<CardTile> = dbQuery {
        val search = filter.query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val conditionCardIds = filter.condition?.let { cond ->
            OwnedCopies
                .select(OwnedCopies.cardId)
                .where {
                    val condMatch = if (cond == CardCondition.NM) {
                        (OwnedCopies.condition eq cond.name) or OwnedCopies.condition.isNull()
                    } else {
                        OwnedCopies.condition eq cond.name
                    }
                    (OwnedCopies.quantity greater 0) and condMatch
                }
                .map { it[OwnedCopies.cardId].value }
                .toSet()
        }

        val filtered = loadAllTiles().filter { card ->
            val matchesOwned = when (filter.owned) {
                OwnedFilter.OWNED -> card.owned
                OwnedFilter.MISSING -> !card.owned
                OwnedFilter.ALL -> true
            }
            val matchesLang = filter.lang.isNullOrBlank() || card.lang.equals(filter.lang, ignoreCase = true)
            val matchesQuery = search == null ||
                    search in card.name.lowercase() ||
                    search in card.setName.lowercase() ||
                    search in card.localId.lowercase()
            val matchesCondition = conditionCardIds == null || card.cardId in conditionCardIds

            matchesOwned && matchesLang && matchesQuery && matchesCondition
        }

        when (filter.sort) {
            CardSort.DATE_ASC -> filtered.sortedWith(
                compareBy<CardTile, String?>(nullsLast()) { it.releaseDate }
                    .thenBy { it.localId }
            )

            CardSort.DATE_DESC -> filtered.sortedWith(
                compareBy<CardTile, String?>(nullsLast(reverseOrder())) { it.releaseDate }
                    .thenByDescending { it.localId }
            )

            CardSort.NAME -> filtered.sortedBy { it.name.lowercase() }
        }
    }

    suspend fun toggleOwned(cardId: Int): CardTile? = dbQuery {
        val versions = CardVersions
            .selectAll()
            .where { CardVersions.cardId eq cardId }
            .map { it.toCardVersionInfo() }
        if (versions.isEmpty()) return@dbQuery null

        val hasCopies = !OwnedCopies
            .selectAll()
            .where { (OwnedCopies.cardId eq cardId) and (OwnedCopies.quantity greater 0) }
            .empty()

        if (hasCopies) {
            OwnedCopies.deleteWhere { OwnedCopies.cardId eq cardId }
        } else {
            val defaultLang = pickDisplayedVersion(versions, emptySet())!!.lang
            OwnedCopies.insert {
                it[this.cardId] = cardId
                it[lang] = defaultLang
                it[condition] = CardCondition.NM.name
                it[variant] = "normal"
                it[quantity] = 1
                it[acquiredDate] = LocalDate.now().toString()
            }
        }
        loadCardTile(cardId)
    }

    suspend fun getStats(): CardStats = dbQuery {
        val tiles = loadAllTiles()
        val copies = OwnedCopies
            .selectAll()
            .where { OwnedCopies.quantity greater 0 }
            .map { it.toOwnedCopy() }

        val byRarity = tiles
            .filter { !it.rarity.isNullOrBlank() && it.rarity != "None" }
            .groupBy { it.rarity!! }
            .map { (rarity, items) ->
                RarityStat(
                    rarity = rarity,
                    owned = items.count { it.owned },
                    total = items.size
                )
            }
            .sortedByDescending { it.total }

        val byEra = tiles
            .groupBy { CardEra.fromCard(it.apiId, it.jpOnly) }
            .entries
            .sortedBy { it.key.ordinal }
            .map { (era, items) ->
                EraStat(
                    era = era.label,
                    owned = items.count { it.owned },
                    total = items.size,
                )
            }

        val bySet = tiles.groupBy { it.setName }

        CardStats(
            totalCount = tiles.size,
            ownedCount = tiles.count { it.owned },
            ownedEn = tiles.count { it.lang == "en" && it.owned },
            ownedJp = tiles.count { it.lang == "ja" && it.owned },
            totalEn = tiles.count { it.lang == "en" },
            totalJp = tiles.count { it.lang == "ja" },
            totalCopies = copies.sumOf { it.quantity },
            moneySpentNok = copies.sumOf { it.pricePaidNok ?: 0 },
            completedSets = bySet.values.count { setCards -> setCards.all { it.owned } },
            totalSets = bySet.size,
            byRarity = byRarity,
            byEra = byEra,
        )
    }

    suspend fun getLanguages(): List<String> = dbQuery {
        loadAllTiles().map { it.lang }.distinct().sorted()
    }

    suspend fun getCardDetail(cardId: Int): CardDetail? = dbQuery {
        val cardRow = Cards
            .selectAll()
            .where { Cards.id eq cardId }
            .singleOrNull() ?: return@dbQuery null

        val tile = loadCardTile(cardId) ?: return@dbQuery null

        val versions = CardVersions
            .selectAll()
            .where { CardVersions.cardId eq cardId }
            .map { it.toCardVersionInfo() }

        val copies = OwnedCopies
            .selectAll()
            .where { OwnedCopies.cardId eq cardId }
            .map { it.toOwnedCopy() }
            .sortedWith(
                compareBy<OwnedCopy> { langPriority(it.lang) }
                    .thenBy { it.lang.lowercase() }
                    .thenBy { (it.condition ?: CardCondition.NM).ordinal }
                    .thenByDescending { it.id }
            )

        val displayed = versions.firstOrNull { it.lang.equals(tile.lang, ignoreCase = true) }

        CardDetail(
            tile = tile,
            dexId = cardRow[Cards.dexId],
            category = cardRow[Cards.category],
            hp = cardRow[Cards.hp],
            types = cardRow[Cards.types].splitCsv(),
            stage = cardRow[Cards.stage],
            evolveFrom = cardRow[Cards.evolveFrom],
            trainerType = cardRow[Cards.trainerType],
            energyType = cardRow[Cards.energyType],
            description = displayed?.description,
            availableVariants = displayed?.variants ?: emptyList(),
            versions = versions,
            copies = copies,
        )
    }

    suspend fun addOwnedCopy(cardId: Int, input: OwnedCopyInput): CardTile? = dbQuery {
        val exists = !Cards.selectAll().where { Cards.id eq cardId }.empty()
        if (!exists) return@dbQuery null

        require(input.quantity > 0) { "Quantity must be greater than 0" }

        OwnedCopies.insert {
            it[this.cardId] = cardId
            it[lang] = input.lang.trim().lowercase()
            it[variant] = input.variant.trim().lowercase().ifEmpty { "normal" }
            it[quantity] = input.quantity
            it[condition] = input.condition?.name
            it[pricePaidNok] = input.pricePaidNok
            it[acquiredDate] = input.acquiredDate.cleanOrNull()
            it[notes] = input.notes.cleanOrNull()
        }

        loadCardTile(cardId)
    }

    suspend fun updateOwnedCopy(copyId: Int, input: OwnedCopyInput): CardTile? = dbQuery {
        val existing = OwnedCopies
            .select(OwnedCopies.cardId)
            .where { OwnedCopies.id eq copyId }
            .singleOrNull() ?: return@dbQuery null

        val cardId = existing[OwnedCopies.cardId].value

        if (input.quantity <= 0) {
            OwnedCopies.deleteWhere { OwnedCopies.id eq copyId }
        } else {
            OwnedCopies.update({ OwnedCopies.id eq copyId }) {
                it[lang] = input.lang.trim().lowercase()
                it[variant] = input.variant.trim().lowercase().ifEmpty { "normal" }
                it[quantity] = input.quantity
                it[condition] = input.condition?.name
                it[pricePaidNok] = input.pricePaidNok
                it[acquiredDate] = input.acquiredDate.cleanOrNull()
                it[notes] = input.notes.cleanOrNull()
            }
        }

        loadCardTile(cardId)
    }

    suspend fun deleteOwnedCopy(copyId: Int): CardTile? = dbQuery {
        val existing = OwnedCopies
            .select(OwnedCopies.cardId)
            .where { OwnedCopies.id eq copyId }
            .singleOrNull() ?: return@dbQuery null

        val cardId = existing[OwnedCopies.cardId].value
        OwnedCopies.deleteWhere { OwnedCopies.id eq copyId }

        loadCardTile(cardId)
    }

    suspend fun upsertCardVersion(cardId: Int, input: CardVersionInput): CardTile? = dbQuery {
        val cardExists = !Cards.selectAll().where { Cards.id eq cardId }.empty()
        if (!cardExists) return@dbQuery null

        val normalizedLang = input.lang.trim().lowercase()
        val existing = CardVersions
            .select(CardVersions.id)
            .where { (CardVersions.cardId eq cardId) and (CardVersions.lang eq normalizedLang) }
            .singleOrNull()

        if (existing != null) {
            CardVersions.update({ CardVersions.id eq existing[CardVersions.id] }) {
                it[localId] = input.localId.trim()
                it[name] = input.name.trim()
                it[setName] = input.setName.trim()
                it[rarity] = input.rarity.cleanOrNull()
                it[description] = input.description.cleanOrNull()
                it[variants] = input.variants.toCsvOrNull()
                it[imagePath] = input.imagePath.cleanOrNull()
                it[apiId] = input.apiId.cleanOrNull()
            }
        } else {
            CardVersions.insert {
                it[this.cardId] = cardId
                it[lang] = normalizedLang
                it[localId] = input.localId.trim()
                it[name] = input.name.trim()
                it[setName] = input.setName.trim()
                it[rarity] = input.rarity.cleanOrNull()
                it[description] = input.description.cleanOrNull()
                it[variants] = input.variants.toCsvOrNull()
                it[imagePath] = input.imagePath.cleanOrNull()
                it[apiId] = input.apiId.cleanOrNull()
            }
        }

        loadCardTile(cardId)
    }
}
