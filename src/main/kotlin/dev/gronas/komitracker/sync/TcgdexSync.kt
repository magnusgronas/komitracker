package dev.gronas.komitracker.sync

import dev.gronas.komitracker.db.CardRepository
import dev.gronas.komitracker.db.CardVersions
import dev.gronas.komitracker.db.initDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path


@Serializable
data class CardBrief(
    val id: String,
    val localId: String,
    val name: String,
    val image: String? = null
)

@Serializable
data class SetBrief(
    val id: String,
    val name: String,
    val releaseDate: String? = null
)

private val json = Json { ignoreUnknownKeys = true }

suspend fun fetchKomiyaCards(client: HttpClient, lang: String = "en"): List<CardBrief> =
    withContext(Dispatchers.IO) {
        val url = "https://api.tcgdex.net/v2/$lang/cards?illustrator=eq:Tomokazu%20Komiya"
        val resp = client.send(
            HttpRequest.newBuilder(URI.create(url)).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        )
        check(resp.statusCode() == 200) { "Failed to fetch cards (${resp.statusCode()})" }

        json.decodeFromString<List<CardBrief>>(resp.body()).filter { it.image == null || "tcgp/" !in it.image }
    }

suspend fun fetchSets(
    client: HttpClient,
    setIds: Collection<String>,
    lang: String = "en",
    maxConcurrent: Int = 8,
): Map<String, SetBrief> = coroutineScope {
    val semaphore = Semaphore(maxConcurrent)

    setIds.distinct().map { setId ->
        async(Dispatchers.IO) {
            semaphore.withPermit {
                val url = "https://api.tcgdex.net/v2/$lang/sets/$setId"
                val resp = client.send(
                    HttpRequest.newBuilder(URI.create(url)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                if (resp.statusCode() == 200) {
                    json.decodeFromString<SetBrief>(resp.body())
                } else {
                    println("Failed to fetch set $setId (${resp.statusCode()})")
                    null
                }
            }
        }
    }.awaitAll()
        .filterNotNull()
        .associateBy { it.id }
}

suspend fun syncImages(
    client: HttpClient,
    cards: List<CardBrief>,
    lang: String = "en",
    out: Path = Path.of("data/images/$lang"),
    maxConcurrent: Int = 8,
) = coroutineScope {
    Files.createDirectories(out)
    val semaphore = Semaphore(maxConcurrent)

    val results = cards.mapNotNull { card ->
        val baseUrl = card.image ?: return@mapNotNull null
        async(Dispatchers.IO) {
            val target = out.resolve("${card.id}.webp")
            if (Files.exists(target)) return@async "skipped"

            semaphore.withPermit {
                val resp = client.send(
                    HttpRequest.newBuilder(URI.create("$baseUrl/high.webp")).GET().build(),
                    HttpResponse.BodyHandlers.ofFile(target),
                )
                if (resp.statusCode() == 200) {
                    "downloaded"
                } else {
                    Files.deleteIfExists(target)
                    println("Failed (${resp.statusCode()}) for ${card.id}")
                    "failed"
                }
            }
        }
    }.awaitAll()

    println(
        "Images -> downloaded: ${results.count { it == "downloaded" }}, " +
                "skipped: ${results.count { it == "skipped" }}, " +
                "failed: ${results.count { it == "failed" }}"
    )
}

suspend fun seedCards(
    repo: CardRepository,
    cards: List<CardBrief>,
    setsById: Map<String, SetBrief>,
    lang: String = "en",
    imagesDir: Path = Path.of("data/images/$lang")
) {
    for ((id, localId, name) in cards) {
        val setId = id.substringBeforeLast("-")
        val set = setsById[setId]
        val hasImage = Files.exists(imagesDir.resolve("$id.webp"))

        repo.insertIfMissing(
            apiId = id,
            lang = lang,
            localId = localId,
            name = name,
            setName = set?.name ?: setId,
            imagePath = if (hasImage) "$lang/$id.webp" else null,
            releaseDate = set?.releaseDate
        )
    }
    println("Seeded ${cards.size} cards into SQLite database.")
}

suspend fun syncFromTCGdex(repo: CardRepository, lang: String = "en") {
    HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
        .use { client ->
            val cards = fetchKomiyaCards(client, lang)
            val setIds = cards.map { it.id.substringBeforeLast("-") }
            val setsById = fetchSets(client, setIds, lang)
            println("Found ${cards.size} Komiya cards ($lang)")

            syncImages(client, cards, lang)
            seedCards(repo, cards, setsById, lang)
        }
}

fun main(args: Array<String>) = runBlocking {
    val lang = args.firstOrNull() ?: "en"
    val repo = CardRepository(initDatabase())
    syncFromTCGdex(repo, lang)
}
