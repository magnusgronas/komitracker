package com.example.com

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

@Serializable
data class ExposedUser(val name: String, val age: Int)

class ExposedUserService(private val database: Database) {
    object Users : IntIdTable() {
        val name = varchar("name", length = 50)
        val age = integer("age")
    }

    fun createSchema() {
        transaction(database) {
            SchemaUtils.create(Users)
        }
    }

    suspend fun create(user: ExposedUser): Int = withContext(Dispatchers.IO) {
        transaction(database) {
            Users.insertAndGetId {
                it[name] = user.name
                it[age] = user.age
            }.value
        }
    }

    suspend fun read(id: Int): ExposedUser? = withContext(Dispatchers.IO) {
        transaction(database) {
            Users.selectAll()
                .where { Users.id eq id }
                .map { ExposedUser(it[Users.name], it[Users.age]) }
                .singleOrNull()
        }
    }

    suspend fun update(id: Int, user: ExposedUser) = withContext(Dispatchers.IO) {
        transaction(database) {
            Users.update({ Users.id eq id }) {
                it[name] = user.name
                it[age] = user.age
            }
        }
    }

    suspend fun delete(id: Int) = withContext(Dispatchers.IO) {
        transaction(database) {
            Users.deleteWhere { Users.id eq id }
        }
    }
}
