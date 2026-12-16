package dev.gronas.komitracker.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path


@Serializable
data class CardImg(
    val id: String,
    val image: String? = null
)

/**
 * Download high-res images for Tomokazu Komiya cards from TCGdex.
 * 
 * Existing files in [out] are and TCG pocket cards are skipped.
 *
 * @param lang Two-letter TCGdex language code (e.g. `"en"`, `"ja"`). 
 * @param out Directory where `<id>.webp` files are saved.
 */
fun syncImages(lang: String = "en", out: Path = Path.of("data/images/$lang")) {
    Files.createDirectories(out)
    val json = Json { ignoreUnknownKeys = true }

    HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
        .use { client ->
            val listUrl = "https://api.tcgdex.net/v2/$lang/cards?illustrator=eq:Tomokazu%20Komiya"
            val listResp = client.send(
                HttpRequest.newBuilder(URI.create(listUrl)).GET().build(),
                HttpResponse.BodyHandlers.ofString()
            )

            check(listResp.statusCode() == 200) {
                "Failed to fetch card list (code: ${listResp.statusCode()}): ${listResp.body()}"
            }

            val cards = json.decodeFromString<List<CardImg>>(listResp.body())
            println("found: ${cards.size} cards")
            var fetchedCards = 0
            var skipped = 0

            for ((id, image) in cards) {
                val baseUrl = image ?: continue
                if ("tcgp/" in baseUrl) continue
                val target = out.resolve("${id}.webp")
                if (Files.exists(target)) {
                    skipped++
                    continue
                }

                println("Fetching image for card with id $id")
                val imgResp = client.send(
                    HttpRequest.newBuilder(URI.create("$baseUrl/high.webp")).GET().build(),
                    HttpResponse.BodyHandlers.ofFile(target)
                )

                if (imgResp.statusCode() == 200) fetchedCards++
                else {
                    Files.deleteIfExists(target)
                    println("Failed (${imgResp.statusCode()}) for $id")
                }
                Thread.sleep(50)
            }
            println("Finished!\nDownloaded ${fetchedCards}, Skipped: ${skipped}, Total cards: ${cards.size}")
        }
}

fun main(args: Array<String>) {
    val lang = args.firstOrNull() ?: "en"
    syncImages(lang)
}
