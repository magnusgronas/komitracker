package dev.gronas.komitracker

import dev.gronas.komitracker.db.CardRepository
import dev.gronas.komitracker.db.initDatabase
import dev.gronas.komitracker.web.configureHtmx
import dev.gronas.komitracker.web.configureRouting
import io.ktor.server.application.Application

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    val db = initDatabase()
    val repo = CardRepository(db)
    // configureRouting(repo)
    configureHtmx(repo)
}
