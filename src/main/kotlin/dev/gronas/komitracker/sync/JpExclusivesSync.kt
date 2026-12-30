package dev.gronas.komitracker.sync

import dev.gronas.komitracker.db.CardRepository
import dev.gronas.komitracker.db.initDatabase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path

@Serializable
data class JpExclusiveCard(
    val id: String,
    val canonicalName: String,
    val jpName: String,
    val setName: String,
    val rarity: String? = null,
    val localId: String,
    val releaseDate: String? = null,
    val imageFile: String? = null,
    val dexId: Int? = null,
    val category: String? = null,
    val hp: Int? = null,
    val types: List<String> = emptyList(),
    val stage: String? = null,
    val evolveFrom: String? = null,
    val trainerType: String? = null,
    val energyType: String? = null,
    val description: String? = null,
    val variants: List<String> = emptyList(),
)

private val json = Json { ignoreUnknownKeys = true }

suspend fun seedJpExclusives(
    repo: CardRepository,
    imagesDir: Path = Path.of("data/images/ja"),
    assetsDir: Path = Path.of("assets/jp-exclusives"),
) {
    val thumbsDir = imagesDir.resolve("thumbs")
    Files.createDirectories(thumbsDir)

    val rawJson = JpExclusiveCard::class.java
        .getResourceAsStream("/jp-exclusives.json")
        ?.bufferedReader()
        ?.use { it.readText() }
        ?: error("Missing classpath resource: /jp-exclusives.json")

    val cards = json.decodeFromString<List<JpExclusiveCard>>(rawJson)
    for (card in cards) {
        val imageFile = card.imageFile
        if (imageFile != null) {
            copyIfMissing(assetsDir.resolve(imageFile), imagesDir.resolve(imageFile))
            copyIfMissing(assetsDir.resolve("thumbs").resolve(imageFile), thumbsDir.resolve(imageFile))
        }
        val hasImage = imageFile != null && Files.exists(imagesDir.resolve(imageFile))

        repo.insertIfMissing(
            apiId = card.id,
            lang = "ja",
            localId = card.localId,
            name = card.jpName,
            rarity = card.rarity,
            canonicalName = card.canonicalName,
            setName = card.setName,
            imagePath = if (hasImage) "ja/$imageFile" else null,
            releaseDate = card.releaseDate,
            jpOnly = true,
            dexId = card.dexId,
            category = card.category,
            hp = card.hp,
            types = card.types,
            stage = card.stage,
            evolveFrom = card.evolveFrom,
            trainerType = card.trainerType,
            energyType = card.energyType,
            description = card.description,
            variants = card.variants,
        )
    }
    println("Seeded ${cards.size} Japanese-exclusive cards.")
}

private fun copyIfMissing(src: Path, dst: Path) {
    if (Files.exists(src) && !Files.exists(dst)) {
        Files.copy(src, dst)
    }
}

fun main() = runBlocking {
    val repo = CardRepository(initDatabase())
    seedJpExclusives(repo)
}
