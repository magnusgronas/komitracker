package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardRepository
import io.ktor.htmx.HxSwap
import io.ktor.htmx.html.hx
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.htmx.hx
import io.ktor.server.http.content.staticFiles
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.link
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
                }
            }
        }

        route("cards") {
            get {
                call.respondText("This is an htmx endpoint")
            }

            hx.get {
                call.respondText("<p>Data loaded with htmx!</p>")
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
