package com.example.com

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.html.respondHtml
import io.ktor.server.html.respondHtmlFragment
import io.ktor.server.http.content.staticResources
import kotlinx.html.*
import kotlin.random.Random
import io.ktor.server.html.*
import io.ktor.server.http.content.*

fun Application.configureRouting() {
    routing {
        val random = Random(System.currentTimeMillis())

        get("/") {
            call.respondHtml {
                leaderboardPage(random)
            }
        }
        
        get("/more-rows") {
            call.respondHtmlFragment {
                table {
                    tbody {
                        randomRows(random)
                    }
                }
            }
        }
        get("/html-dsl") {
            call.respondHtml {
                body {
                    h1 { +"HTML" }
                    ul {
                        for (n in 1..10) {
                            li { +"$n" }
                        }
                    }
                }
            }
        }
        staticResources("/static", "static")
        get("/json/kotlinx-serialization") {
            call.respond(mapOf("hello" to "world"))
        }
    }
}