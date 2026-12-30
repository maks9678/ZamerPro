package com.zamerpro.server

import java.io.PrintWriter
import java.sql.Connection
import java.sql.DriverManager
import java.util.UUID
import java.util.logging.Logger
import javax.sql.DataSource

/** Чистая база на каждый тест: H2 в памяти или PostgreSQL из TEST_DB_URL. */
fun testDatabase(): Database {
    val external = System.getenv("TEST_DB_URL")
    val url = external
        ?: "jdbc:h2:mem:${UUID.randomUUID()};MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
    val db = Database(
        DriverDataSource(url, System.getenv("TEST_DB_USER") ?: "sa", System.getenv("TEST_DB_PASSWORD") ?: "")
    )
    if (external != null) {
        db.transaction { update("DROP TABLE IF EXISTS files, messages, invites, members, sites, sessions, users") }
    }
    db.migrate()
    return db
}

private class DriverDataSource(
    private val url: String,
    private val user: String,
    private val password: String,
) : DataSource {
    override fun getConnection(): Connection = DriverManager.getConnection(url, user, password)
    override fun getConnection(username: String, password: String): Connection =
        DriverManager.getConnection(url, username, password)
    override fun getLogWriter(): PrintWriter? = null
    override fun setLogWriter(out: PrintWriter?) = Unit
    override fun setLoginTimeout(seconds: Int) = Unit
    override fun getLoginTimeout() = 0
    override fun getParentLogger(): Logger = Logger.getGlobal()
    override fun <T : Any?> unwrap(iface: Class<T>?): T = throw UnsupportedOperationException()
    override fun isWrapperFor(iface: Class<*>?) = false
}
