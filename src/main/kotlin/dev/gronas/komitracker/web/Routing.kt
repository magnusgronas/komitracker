package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardRepository
import dev.gronas.komitracker.db.CardSort
import io.ktor.htmx.HxSwap
import io.ktor.htmx.html.hx
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.html.respondHtmlPartial
import io.ktor.server.htmx.hx
import io.ktor.server.http.content.staticFiles
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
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
                        button {
                            id = "cards-button"
                            attributes.hx {
                                get = "/cards"
                                target = "#result"
                                swap = HxSwap.innerHtml
                                trigger = "click"
                            }
                            +"Load data"
                        }

                        div {
                            id = "result"
                            +"Cards will load here"
                        }
                    }
                    cardGrid()
                }
            }
        }

        route("cards") {
            get {
                call.respondText("This is an htmx endpoint")
            }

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
                            div("card-tile") {
                                card.imagePath?.let { path ->
                                    img(alt = card.name, src = "/images/$path", classes = "card-image") {
                                        attributes["loading"] = "lazy"
                                    }
                                }
                                p { +card.name }
                            }
                        }
                    }

                }
            }

            hx {
                target("#result") {
                    get {
                        call.respondText("<p>Data loaded with htmx!</p>")
                    }
                }
            }
        }
    }
}
