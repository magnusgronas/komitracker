package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardFilter
import dev.gronas.komitracker.db.CardRepository
import dev.gronas.komitracker.db.CardSort
import dev.gronas.komitracker.db.OwnedFilter
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.html.respondHtmlPartial
import io.ktor.server.htmx.hx
import io.ktor.server.http.content.staticFiles
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.html.div
import kotlinx.html.id
import kotlinx.html.p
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
                        id = "stats"
                        attributes["hx-get"] = "cards/stats"
                        attributes["hx-trigger"] = "load, statsChanged from:body"
                    }
                    div {
                        id = "cards"
                        attributes["hx-get"] = "/cards"
                        attributes["hx-trigger"] = "load"
                    }
                    filterBar()
                }
            }
        }

        get("/favicon.ico") {
            call.respondRedirect("/static/favicon.ico", permanent = true)
        }

        route("/cards") {
            hx.get {
                val filter = CardFilter(
                    query = call.request.queryParameters["q"],
                    owned = when (call.request.queryParameters["owned"]) {
                        "owned" -> OwnedFilter.OWNED
                        "missing" -> OwnedFilter.MISSING
                        else -> OwnedFilter.ALL
                    },
                    lang = call.request.queryParameters["lang"]?.takeIf { it.isNotBlank() },
                    sort = when (call.request.queryParameters["sort"]) {
                        "name" -> CardSort.NAME
                        "date_asc" -> CardSort.DATE_ASC
                        else -> CardSort.DATE_DESC
                    }
                )
                val cards = repo.getAllCards(filter)
                call.respondHtmlPartial {
                    div("card-grid") {
                        for (card in cards) {
                            cardTile(card)
                        }
                    }
                }
            }


            hx.get("/stats") {
                val stats = repo.getStats()
                call.respondHtmlPartial {
                    statsBar(stats)
                }

            }

            post("/{id}/toggle-owned") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing id")
                val updated = repo.toggleOwned(id)
                    ?: return@post call.respond(HttpStatusCode.NotFound, "Card not found")

                call.response.headers.append("HX-Trigger", "statsChanged")
                call.respondHtmlPartial {
                    toggleOwnedButton(updated)
                }
            }
        }
    }
}
