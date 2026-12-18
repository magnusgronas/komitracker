package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardRepository
import dev.gronas.komitracker.db.CardSort
import dev.gronas.komitracker.db.CardTile
import io.ktor.htmx.HxSwap
import io.ktor.htmx.html.hx
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.html.respondHtmlPartial
import io.ktor.server.htmx.hx
import io.ktor.server.http.content.staticFiles
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.classes
import kotlinx.html.div
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.link
import kotlinx.html.p
import kotlinx.html.script
import java.io.File

fun Application.configureRouting(repo: CardRepository) {
    routing {

        get("/") {
            val cards = repo.getAllCards()
            call.respondText("Loaded ${cards.size} Komiya cards!")
        }
    }
}

fun Application.configureHtmx(repo: CardRepository) {
    routing {
        staticResources("/static", "static")
        staticFiles("/images", File("data/images"))

        get("/") {
            call.respondHtml {
                pageLayout {
                    div {
                        id = "content"
                        attributes["hx-get"] = "/cards"
                        attributes["hx-trigger"] = "load"
                    }
                }
            }
        }

        route("cards") {
            hx.get {
                val sort = when (call.request.queryParameters["sort"]) {
                    "date_asc" -> CardSort.DATE_ASC
                    "name" -> CardSort.NAME
                    else -> CardSort.DATE_DESC
                }
                val cards = repo.getAllCards(sort)
                call.respondHtmlPartial {
                    p { +"Total amount of cards ${cards.count { it.lang == "en" }} (en), ${cards.count { it.lang == "ja" }} (jp)" }
                    div("card-grid") {
                        for (card in cards) {
                            cardTile(card)
                        }
                    }

                }
            }

            post("/{id}/toggle-owned") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing id")
                val updated = repo.toggleOwned(id)
                    ?: return@post call.respond(HttpStatusCode.NotFound, "Card not found")

                call.respondHtmlPartial {
                    toggleOwnedButton(updated)
                }
            }
        }
    }
}
