package dev.gronas.komitracker.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

data class CardTile(
    val cardId: Int,
    val owned: Boolean,
    val lang: String,
    val name: String,
    val localId: String,
    val setName: String,
    val imagePath: String?
)

private fun ResultRow.toCardTile() = CardTile(
    cardId = this[Cards.id].value,
    owned = this[Cards.owned],
    lang = this[CardVersions.lang],
    name = this[Cards.canonicalName],
    localId = this[CardVersions.localId],
    setName = this[CardVersions.setName],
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
        imagePath: String?,
        releaseDate: String? = null
    ) = dbQuery {
        val exists = !CardVersions
            .selectAll()
            .where { CardVersions.apiId eq apiId }
            .empty()

        if (exists) return@dbQuery

        val newCardId = Cards.insertAndGetId {
            it[canonicalName] = name
            it[this.releaseDate] = releaseDate
            it[selectedLang] = lang
        }

        CardVersions.insert {
            it[cardId] = newCardId
            it[this.lang] = lang
            it[this.apiId] = apiId
            it[this.localId] = localId
            it[this.name] = name
            it[this.setName] = setName
            it[this.imagePath] = imagePath
        }
    }

    suspend fun getAllCards(): List<CardTile> = dbQuery {
        (Cards innerJoin CardVersions)
            .selectAll()
            .where { CardVersions.lang eq Cards.selectedLang }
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
}
