package com.zamerpro.server

import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import javax.sql.DataSource

/** Тонкая обёртка над JDBC. SQL общий для PostgreSQL и H2. */
class Database(private val source: DataSource) {

    /** Выполняет [block] в одной транзакции: при исключении всё откатывается. */
    fun <T> transaction(block: Connection.() -> T): T = source.connection.use { connection ->
        connection.autoCommit = false
        try {
            connection.block().also { connection.commit() }
        } catch (e: Throwable) {
            connection.rollback()
            throw e
        }
    }

    /** Создаёт недостающие таблицы из schema.sql. */
    fun migrate() {
        val schema = checkNotNull(javaClass.getResource("/schema.sql")) { "Нет schema.sql" }.readText()
        transaction {
            schema.split(';').filter { it.isNotBlank() }.forEach { update(it) }
        }
    }
}

fun Connection.update(sql: String, vararg args: Any?): Int =
    prepareStatement(sql).use { it.bind(args).executeUpdate() }

fun <T> Connection.query(sql: String, vararg args: Any?, map: (ResultSet) -> T): List<T> =
    prepareStatement(sql).use { statement ->
        statement.bind(args).executeQuery().use { rows ->
            buildList { while (rows.next()) add(map(rows)) }
        }
    }

private fun PreparedStatement.bind(args: Array<out Any?>): PreparedStatement {
    args.forEachIndexed { index, value -> setObject(index + 1, value) }
    return this
}
