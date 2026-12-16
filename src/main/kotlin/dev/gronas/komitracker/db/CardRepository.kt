package dev.gronas.komitracker.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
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

        }
    }
}
