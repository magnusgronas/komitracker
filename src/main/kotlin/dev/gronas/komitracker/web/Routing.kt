package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.htmx.*
import io.ktor.server.http.content.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.html.div
import kotlinx.html.id
import kotlinx.html.p
import kotlinx.html.span
import java.io.File

private fun Parameters.toOwnedCopyInput() = OwnedCopyInput(
    lang = this["lang"]?.takeIf { it.isNotBlank() } ?: "en",
    variant = this["variant"]?.takeIf { it.isNotBlank() } ?: "normal",
    quantity = this["quantity"]?.toIntOrNull() ?: 1,
    condition = CardCondition.fromString(this["condition"]),
    pricePaidNok = this["price_paid_nok"]?.toIntOrNull(),
    acquiredDate = this["date_acquired"]?.takeIf { it.isNotBlank() },
    notes = this["notes"]?.takeIf { it.isNotBlank() },
)

private suspend fun respondModalUpdate(
    call: ApplicationCall,
    repo: CardRepository,
    cardId: Int,
    notice: ModalToast? = null,
) {
    val detail = repo.getCardDetail(cardId)
        ?: return call.respond(HttpStatusCode.NotFound, "Card not found")

    call.response.headers.append("HX-Trigger", "statsChanged")
    call.respondHtmlPartial {
        cardModal(detail, notice)
        cardTile(detail.tile, oob = true)
    }
}

fun Application.configureHtmx(repo: CardRepository) {
    routing {
        staticResources("/static", "static") {
            if (developmentMode) listOf(CacheControl.NoCache(null))
            else cacheControl { listOf(CacheControl.MaxAge(60 * 60 * 24 * 30)) }
        }
        staticFiles("/images", File("data/images")) {
            cacheControl { listOf(CacheControl.MaxAge(60 * 60 * 24 * 30)) }
        }

        get("/") {
            val langs = repo.getLanguages()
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
                        attributes["hx-include"] = ".floating-bar-form"
                    }
                    filterBar(langs)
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
                    condition = CardCondition.fromString(call.request.queryParameters["condition"]),
                    sort = when (call.request.queryParameters["sort"]) {
                        "name" -> CardSort.NAME
                        "date_asc" -> CardSort.DATE_ASC
                        else -> CardSort.DATE_DESC
                    }
                )
                val cards = repo.getAllCards(filter)
                call.respondHtmlPartial {
                    if (cards.isNotEmpty()) {
                        div("card-grid") {
                            for (card in cards) {
                                cardTile(card)
                            }
                        }
                    } else {
                        div("empty-state") {
                            div("empty-card-slot") {
                                span("empty-pokeball") {}
                            }
                            p("empty-state-title") { +"No cards match your filters" }
                            p("empty-state-sub") { +"Try adjusting or clearing your filters." }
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

            hx.get("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, "Invalid id")
                val detail = repo.getCardDetail(id)
                    ?: return@get call.respond(HttpStatusCode.NotFound, "Card not found")

                call.respondHtmlPartial {
                    cardModal(detail)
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

            post("/{id}/copies") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Invalid id")
                val input = call.receiveParameters().toOwnedCopyInput()
                if (input.quantity <= 0) {
                    return@post call.respond(HttpStatusCode.BadRequest, "Quantity must be greater than 0")
                }

                repo.addOwnedCopy(id, input)
                    ?: return@post call.respond(HttpStatusCode.NotFound, "Card not found")

                respondModalUpdate(call, repo, id, ModalToast.ADDED)
            }

            post("/{id}/copies/{copyId}") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Invalid id")
                val copyId = call.parameters["copyId"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Invalid copyId")
                val input = call.receiveParameters().toOwnedCopyInput()

                repo.updateOwnedCopy(copyId, input)
                    ?: return@post call.respond(HttpStatusCode.NotFound, "Copy not found")

                respondModalUpdate(call, repo, id, ModalToast.UPDATED)
            }

            post("/{id}/copies/{copyId}/delete") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Invalid id")
                val copyId = call.parameters["copyId"]?.toIntOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, "Invalid copyId")

                repo.deleteOwnedCopy(copyId)
                    ?: return@post call.respond(HttpStatusCode.NotFound, "Copy not found")

                respondModalUpdate(call, repo, id, ModalToast.DELETED)
            }

        }
    }
}
