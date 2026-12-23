package dev.gronas.komitracker.db

import org.jetbrains.exposed.v1.jdbc.Database
import java.io.File
import io.ktor.server.application.*
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection

fun initDatabase(): Database {
    File("data").mkdirs()
    val database = Database.connect(
        url = "jdbc:sqlite:data/komitracker.db?journal_mode=WAL&foreign_keys=on&busy_timeout=5000",
        driver = "org.sqlite.JDBC",
    )
    TransactionManager.manager.defaultIsolationLevel = Connection.TRANSACTION_SERIALIZABLE

    transaction(database) {
        SchemaUtils.create(Cards, CardVersions, OwnedCopies)
    }

    return database
}
