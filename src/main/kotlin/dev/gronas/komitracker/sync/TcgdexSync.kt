package dev.gronas.komitracker.sync

import dev.gronas.komitracker.db.CardRepository
import dev.gronas.komitracker.db.initDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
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
data class TcgdexPricing(
    val tcgplayer: JsonObject? = null
)

@Serializable
data class TcgdexVariants(
    val normal: Boolean = false,
    val reverse: Boolean = false,
    val holo: Boolean = false,
    val firstEdition: Boolean = false,
    val wPromo: Boolean = false,
) {
    fun toList(): List<String> = buildList {
        if (normal) add("normal")
        if (reverse) add("reverse")
        if (holo) add("holo")
        if (firstEdition) add("first_edition")
        if (wPromo) add("w_promo")
    }
}

@Serializable
data class TcgdexCardDetail(
    val id: String,
    val rarity: String? = null,
    val category: String? = null,
    val dexId: List<Int>? = null,
    val hp: Int? = null,
    val types: List<String>? = null,
    val stage: String? = null,
    val evolveFrom: String? = null,
    val trainerType: String? = null,
    val energyType: String? = null,
    val description: String? = null,
    val variants: TcgdexVariants? = null,
    val pricing: TcgdexPricing? = null,
) {
    fun allVariants(): List<String> = buildSet {
        variants?.toList()?.let(::addAll)
        pricing?.tcgplayer?.keys?.forEach { key ->
            when (key) {
                "normal", "unlimited", "unlimited-normal" -> add("normal")
                "reverse-holofoil" -> add("reverse")
                "holofoil", "unlimited-holofoil" -> add("holo")
                "1st-edition", "1st-edition-normal" -> add("first_edition")
                "1st-edition-holofoil" -> {
                    add("holo")
                    add("first_edition")
                }
            }
        }
    }.toList()
}

@Serializable
data class CardCount(
    val official: Int = 0,
    val total: Int = 0
)

@Serializable
data class SetBrief(
    val id: String,
    val name: String,
    val releaseDate: String? = null,
    val cardCount: CardCount? = null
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

suspend fun fetchCardDetails(
    client: HttpClient,
    cardIds: Collection<String>,
    lang: String = "en",
    maxConcurrent: Int = 8,
): Map<String, TcgdexCardDetail> = coroutineScope {
    val semaphore = Semaphore(maxConcurrent)

    cardIds.distinct().map { cardId ->
        async(Dispatchers.IO) {
            semaphore.withPermit {
                val url = "https://api.tcgdex.net/v2/$lang/cards/$cardId"
                val resp = client.send(
                    HttpRequest.newBuilder(URI.create(url)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                if (resp.statusCode() == 200) {
                    json.decodeFromString<TcgdexCardDetail>(resp.body())
                } else {
                    println("Failed to fetch card $cardId (${resp.statusCode()})")
                    null
                }
            }
        }
    }.awaitAll()
        .filterNotNull()
        .associateBy { it.id }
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
    quality: String = "high",
    out: Path = Path.of("data/images/$lang"),
    maxConcurrent: Int = 8,
) = coroutineScope {
    Files.createDirectories(out)
    val semaphore = Semaphore(maxConcurrent)

    val results = cards.mapNotNull { card ->
        val baseUrl = card.image ?: return@mapNotNull null
        async(Dispatchers.IO) {
            val target = out.resolve("${card.id}.avif")
            if (Files.exists(target)) return@async "skipped"

            semaphore.withPermit {
                val resp = client.send(
                    HttpRequest.newBuilder(URI.create("$baseUrl/$quality.avif")).GET().build(),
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
    detailsById: Map<String, TcgdexCardDetail>,
    lang: String = "en",
    imagesDir: Path = Path.of("data/images/$lang")
) {
    for ((id, localId, name) in cards) {
        val setId = id.substringBeforeLast("-")
        val set = setsById[setId]
        val detail = detailsById[id]
        val hasImage = Files.exists(imagesDir.resolve("$id.avif"))
        val officialCount = set?.cardCount?.official ?: 0
        val formattedLocalId = if (officialCount > 0) "$localId/$officialCount" else localId

        val rarity = when (id) {
            "tk-ex-latio-4" -> "latios"
            "2015xy-4", "2016xy-7", "2022swsh-14" -> "mcdonalds"
            "basep-32", "basep-43", "xyp-XY187", "bwp-BW12", "pop2-15" -> "Promo"
            else -> detail?.rarity
        }

        val trainerType = when (id) {
            "neo1-86" -> "Tool"
            "neo4-92" -> "Stadium"
            "neo1-100",
            "neo1-101",
            "ecard1-155",
            "neo4-102",
            "neo1-102" -> "Item"

            else -> detail?.trainerType?.takeIf { detail.category == "Trainer" }
        }

        repo.insertIfMissing(
            apiId = id,
            lang = lang,
            localId = formattedLocalId,
            name = name,
            setName = set?.name ?: setId,
            rarity = rarity,
            imagePath = if (hasImage) "$lang/$id.avif" else null,
            releaseDate = set?.releaseDate,
            dexId = detail?.dexId?.firstOrNull(),
            category = detail?.category,
            hp = detail?.hp,
            types = detail?.types ?: emptyList(),
            stage = detail?.stage,
            evolveFrom = detail?.evolveFrom,
            trainerType = trainerType,
            energyType = detail?.energyType?.takeIf { detail.category == "Energy" },
            description = detail?.description,
            variants = detail?.allVariants() ?: emptyList(),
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
            val detailsById = fetchCardDetails(client, cards.map { it.id }, lang)
            println("Found ${cards.size} Komiya cards ($lang)")

            syncImages(client, cards, lang, "high", Path.of("data/images/$lang"))
            syncImages(client, cards, lang, "low", Path.of("data/images/$lang/thumbs"))
            seedCards(repo, cards, setsById, detailsById, lang)
        }
}

fun main(args: Array<String>) = runBlocking {
    val lang = args.firstOrNull() ?: "en"
    val repo = CardRepository(initDatabase())
    syncFromTCGdex(repo, lang)
}
