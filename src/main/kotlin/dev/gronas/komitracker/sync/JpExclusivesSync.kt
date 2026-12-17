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
)

private val json = Json { ignoreUnknownKeys = true }

suspend fun seedJpExclusives(
    repo: CardRepository,
    imagesDir: Path = Path.of("data/images/ja"),
) {
    Files.createDirectories(imagesDir)

    val rawJson = JpExclusiveCard::class.java
        .getResourceAsStream("/jp-exclusives.json")
        ?.bufferedReader()
        ?.use { it.readText() }
        ?: error("Missing classpath resource: /jp-exclusives.json")

    val cards = json.decodeFromString<List<JpExclusiveCard>>(rawJson)
    for (card in cards) {
        val hasImage = card.imageFile != null && Files.exists(imagesDir.resolve(card.imageFile))

        repo.insertIfMissing(
            apiId = card.id,
            lang = "ja",
            localId = card.localId,
            name = card.jpName,
            rarity = card.rarity,
            canonicalName = card.canonicalName,
            setName = card.setName,
            imagePath = if (hasImage) "ja/${card.imageFile}" else null,
            releaseDate = card.releaseDate,
            jpOnly = true,
        )
    }
    println("Seeded ${cards.size} Japanese-exclusive cards.")
}

fun main() = runBlocking {
    val repo = CardRepository(initDatabase())
    seedJpExclusives(repo)
}
