package dev.gronas.komitracker.db

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

object Cards : IntIdTable("cards") {
    val canonicalName = text("canonical_name")
    val releaseDate = text("release_date").nullable()
    val owned = bool("owned").default(false)
    val jpOnly = bool("jp_only").default(false)
    val selectedLang = varchar("selected_lang", 8).default("en")
    val notes = text("notes").nullable()
}

object CardVersions : IntIdTable("card_versions") {
    val cardId = reference("card_id", Cards, onDelete = ReferenceOption.CASCADE)
    val lang = varchar("lang", 8)
    val apiId = text("api_id").nullable().uniqueIndex()
    val localId = text("local_id")
    val name = text("name")
    val rarity = text("rarity").nullable()
    val setName = text("set_name")
    val imagePath = text("image_path").nullable()

    init {
        uniqueIndex(cardId, lang)
    }
}
