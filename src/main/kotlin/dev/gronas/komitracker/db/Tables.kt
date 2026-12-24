package dev.gronas.komitracker.db

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

object Cards : IntIdTable("cards") {
    val canonicalName = text("canonical_name")
    val releaseDate = text("release_date").nullable()
    val jpOnly = bool("jp_only").default(false)
    val dexId = integer("dex_id").nullable()
    val category = text("category").nullable()
    val hp = integer("hp").nullable()
    val types = text("types").nullable()
    val stage = text("stage").nullable()
    val evolveFrom = text("evolve_from").nullable()
    val trainerType = text("trainer_type").nullable()
    val energyType = text("energy_type").nullable()
}

object CardVersions : IntIdTable("card_versions") {
    val cardId = reference("card_id", Cards, onDelete = ReferenceOption.CASCADE)
    val lang = varchar("lang", 8)
    val apiId = text("api_id").nullable().uniqueIndex()
    val localId = text("local_id")
    val name = text("name")
    val rarity = text("rarity").nullable()
    val setName = text("set_name")
    val description = text("description").nullable()
    val variants = text("variants").nullable()
    val imagePath = text("image_path").nullable()

    init {
        uniqueIndex(cardId, lang)
    }
}

object OwnedCopies : IntIdTable("owned_copies") {
    val cardId = reference("card_id", Cards, onDelete = ReferenceOption.CASCADE)
    val lang = varchar("lang", 8).default("en")
    val variant = text("variant").default("normal")
    val quantity = integer("quantity").default(1)
    val condition = text("condition").nullable()
    val pricePaidNok = integer("price_paid_nok").nullable()
    val acquiredDate = text("acquired_date").nullable()
    val notes = text("notes").nullable()
}
