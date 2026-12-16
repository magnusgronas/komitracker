package dev.gronas.komitracker

import dev.gronas.komitracker.db.initDatabase
import io.ktor.server.application.Application

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    val db = initDatabase()
}
