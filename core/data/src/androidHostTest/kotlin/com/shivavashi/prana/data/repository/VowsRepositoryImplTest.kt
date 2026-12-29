package com.shivavashi.prana.data.repository

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowPast
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Vows against the real queries. */
@OptIn(ExperimentalCoroutinesApi::class)
class VowsRepositoryImplTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { PranaDatabase.Schema.create(it) }
    private val vows = VowsRepositoryImpl(PranaDatabase(driver), testStorage())
    private val vow = Vow(
        0,
        "Morning",
        "For peace",
        listOf("Lamp", "Shloka"),
        40,
        LocalDate(2026, 12, 1),
        restartOnMiss = true,
    )
    private val today = LocalDate(2026, 12, 1)

    @AfterTest
    fun tearDown() = driver.close()

    private suspend fun all() = vows.observeVows().first()

    @Test
    fun create_storesEveryFieldNewestFirst() = runTest {
        assertEquals(Outcome.Success(1L), vows.create(vow))
        assertEquals(Outcome.Success(2L), vows.create(vow.copy(intention = "")))
        assertEquals(listOf(vow.copy(id = 2, intention = ""), vow.copy(id = 1)), all())
    }

    @Test
    fun update_replacesEveryFieldOfOneActiveVow() = runTest {
        vows.create(vow)
        vows.create(vow)
        vows.setDone(1, today, position = 1, isDone = true)
        val edited = vow.copy(
            id = 1,
            name = "Evening",
            actions = listOf("Walk"),
            length = 21,
            startDay = LocalDate(2026, 11, 1),
            done = mapOf(today to setOf(0)),
            past = VowPast(listOf(true, false), 1, resumeDay = today, earlierKept = 4, earlierMissed = 2),
        )
        assertEquals(Outcome.Success(Unit), vows.update(edited))
        assertEquals(listOf(vow.copy(id = 2), edited), all())
    }

    @Test
    fun update_neverChangesAClosedVowOrBringsARemovedOneBack() = runTest {
        vows.create(vow)
        val closed = vow.copy(id = 1, status = VowStatus.ENDED, closedDay = today)
        vows.close(closed)
        vows.update(vow.copy(id = 1, name = "Evening"))
        vows.update(vow.copy(id = 7))
        assertEquals(listOf(closed), all())
    }

    @Test
    fun close_happensOnlyOnce() = runTest {
        vows.create(vow)
        val done = vow.copy(
            id = 1,
            status = VowStatus.COMPLETED,
            closedDay = LocalDate(2027, 1, 9),
            keptTurns = 39,
            missedTurns = 1,
        )
        vows.close(done)
        vows.close(done.copy(status = VowStatus.ENDED, keptTurns = 0))
        assertEquals(listOf(done), all())
    }

    @Test
    fun delete_removesOnlyThatVow() = runTest {
        vows.create(vow)
        vows.create(vow)
        vows.delete(1)
        assertEquals(listOf(2L), all().map { it.id })
    }

    @Test
    fun storageFailure_isReported() = runTest {
        driver.execute(null, "DROP TABLE sankalpaEntity", 0)
        assertIs<Outcome.Failure>(vows.create(vow))
    }

    @Test
    fun setDone_ticksAndUnticksOneActionOfOneDay() = runTest {
        vows.create(vow)
        vows.create(vow)
        val yesterday = LocalDate(2026, 11, 30)
        // Ticking twice is the same as once.
        listOf(today to 1, today to 0, yesterday to 1, today to 1).forEach { (day, position) ->
            assertEquals(Outcome.Success(Unit), vows.setDone(1, day, position, isDone = true))
        }
        assertEquals(mapOf(today to setOf(0, 1), yesterday to setOf(1)), all().last().done)
        assertEquals(emptyMap(), all().first().done)

        vows.setDone(1, today, position = 0, isDone = false)
        vows.setDone(1, yesterday, position = 1, isDone = false)
        assertEquals(mapOf(today to setOf(1)), all().last().done)
    }

    @Test
    fun setDone_neverChangesAClosedVow() = runTest {
        vows.create(vow)
        vows.setDone(1, today, position = 0, isDone = true)
        vows.close(vow.copy(id = 1, status = VowStatus.ENDED, closedDay = today))
        vows.setDone(1, today, position = 1, isDone = true)
        vows.setDone(1, today, position = 0, isDone = false)
        assertEquals(mapOf(today to setOf(0)), all().single().done)
    }

    @Test
    fun delete_removesTheActionsAndTicksToo() = runTest {
        vows.create(vow)
        vows.setDone(1, today, position = 0, isDone = true)
        vows.delete(1)
        val queries = PranaDatabase(driver).sankalpaQueries
        assertEquals(emptyList(), queries.selectActions().executeAsList())
        assertEquals(emptyList(), queries.selectTicks().executeAsList())
    }

    @Test
    fun restore_bringsBackAnEndedAndARemovedVowAsTheyWere() = runTest {
        repeat(3) { vows.create(vow) }
        vows.setDone(2, today, position = 1, isDone = true)
        val before = all()
        val active = before.single { it.id == 2L }

        vows.close(active.copy(status = VowStatus.ENDED, closedDay = today, missedTurns = 1))
        val ended = all()
        assertEquals(Outcome.Success(Unit), vows.restore(active))
        assertEquals(before, all())

        vows.close(ended.single { it.id == 2L })
        vows.delete(2)
        assertEquals(Outcome.Success(Unit), vows.restore(ended.single { it.id == 2L }))
        assertEquals(ended, all())
    }

    private val japaVow = vow.copy(
        actions = emptyList(),
        length = 10,
        restartOnMiss = false,
        rhythm = VowRhythm.Once(VowTarget(1_000, unit = null)),
    )

    private fun japaOn(countId: Long, day: LocalDate, amount: Long) =
        PranaDatabase(driver).japaCountQueries.insertDaily(countId, day.toString(), amount)

    @Test
    fun create_storesEveryRhythm() = runTest {
        val rhythms = listOf(
            VowRhythm.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
            VowRhythm.Monthly(15),
            VowRhythm.Monthly(null),
            VowRhythm.Once(),
            VowRhythm.Once(VowTarget(700, "verses")),
            VowRhythm.Once(VowTarget(99_999_999, unit = null)),
        )
        rhythms.forEach { vows.create(vow.copy(rhythm = it)) }
        assertEquals(rhythms.reversed(), all().map { it.rhythm })
    }

    /** Phones and backup files already have it so. */
    @Test
    fun aTarget_isStoredWithItsUnitAsTheOnlyAction() = runTest {
        val targets = listOf(VowTarget(700, "verses"), VowTarget(1_000, unit = null))
        val expected = targets.map { vow.copy(actions = emptyList(), rhythm = VowRhythm.Once(it)) }
        expected.forEach { vows.create(it) }
        val rows = PranaDatabase(driver).sankalpaQueries.selectActions().executeAsList()
        assertEquals(listOf("verses", "japa"), rows.map { it.title })
        assertEquals(expected, all().reversed().map { it.copy(id = 0) })
        // Undo writes it again.
        all().forEach { vows.restore(it) }
        assertEquals(expected, all().reversed().map { it.copy(id = 0) })
    }

    @Test
    fun setAmount_replacesTheDaysAmountUntilTheVowIsClosed() = runTest {
        vows.create(vow.copy(actions = emptyList(), rhythm = VowRhythm.Once(VowTarget(700, "verses"))))
        vows.setAmount(1, today, 12)
        vows.setAmount(1, today, 30)
        assertEquals(mapOf(today to 30), all().single().amounts)
        vows.setAmount(1, today, 0)
        assertEquals(emptyMap(), all().single().amounts)

        vows.close(all().single().copy(status = VowStatus.ENDED, closedDay = today))
        vows.setAmount(1, today, 5)
        assertEquals(emptyMap(), all().single().amounts)
        vows.delete(1)
        assertEquals(emptyList(), PranaDatabase(driver).sankalpaQueries.selectAmounts().executeAsList())
    }

    @Test
    fun aJapaTarget_countsTheJapaOfItsOwnDaysOnly() = runTest {
        vows.create(japaVow)
        vows.create(vow)
        japaOn(1, LocalDate(2026, 11, 30), 5_000)
        japaOn(1, today, 100)
        // A count that isn't there any more; its japa was done all the same.
        japaOn(77, today, 8)
        japaOn(1, LocalDate(2026, 12, 10), 20)
        japaOn(1, LocalDate(2026, 12, 11), 5_000)
        assertEquals(listOf(0L, 128L), all().map { it.total })
    }

    @Test
    fun japaSince_addsUpAllCountsFromThatDayOn() = runTest {
        val tomorrow = LocalDate(2026, 12, 2)
        japaOn(1, LocalDate(2026, 11, 30), 5_000)
        japaOn(1, today, 100)
        japaOn(77, today, 8)
        japaOn(1, tomorrow, 20)
        assertEquals(Outcome.Success(mapOf(today to 108L, tomorrow to 20L)), vows.japaSince(today))
    }

    /** Counting runs this on every tap, so without such a target it must cost nothing. */
    @Test
    fun japaIsReadOnlyWhileAnActiveVowCountsIt() = runTest(UnconfinedTestDispatcher()) {
        val reads = mutableListOf<String>()
        val recording = readingFrom(driver) { sql -> if ("dailyCountEntity" in sql) reads += sql }
        val watched = VowsRepositoryImpl(PranaDatabase(recording), testStorage())
        var shown = emptyList<Vow>()
        backgroundScope.launch { watched.observeVows().collect { shown = it } }
        watched.create(vow)
        japaOn(1, today, 100)
        assertEquals(1, shown.size)
        assertEquals(emptyList(), reads)

        watched.create(japaVow)
        japaOn(2, today, 8)
        assertEquals(108L, shown.first().total)

        watched.close(shown.first().copy(status = VowStatus.ENDED, closedDay = today))
        reads.clear()
        japaOn(3, today, 5)
        assertEquals(emptyList(), reads)
    }

    @Test
    fun aClosedJapaTarget_staysAsItWas_andUndoCountsNothingTwice() = runTest {
        vows.create(japaVow)
        japaOn(1, today, 100)
        val before = all().single()
        vows.close(
            before.copy(
                status = VowStatus.ENDED,
                closedDay = today,
                amounts = mapOf(today to 100),
                japa = emptyMap(),
            ),
        )
        japaOn(2, today, 50)
        assertEquals(100L, all().single().total)
        vows.restore(before)
        assertEquals(150L, all().single().total)
    }

    /**
     * Closing moves the japa into the amounts, so rows from before and after it together would count it twice. Here the
     * vow is closed on a connection of its own while the page is between two tables.
     */
    @Test
    fun aVowClosedWhileItIsRead_neverCountsItsJapaTwice() = runTest {
        val file = File.createTempFile("vows", ".db")
        val phone = JdbcSqliteDriver("jdbc:sqlite:${file.path}")
        val other = JdbcSqliteDriver("jdbc:sqlite:${file.path}")
        try {
            // Lets one connection write while another reads.
            phone.executeQuery(null, "PRAGMA journal_mode=WAL", { it.next() }, 0)
            PranaDatabase.Schema.create(phone)
            val writer = VowsRepositoryImpl(PranaDatabase(other), testStorage())
            writer.create(japaVow)
            PranaDatabase(other).japaCountQueries.insertDaily(1, today.toString(), 100)
            val closed = writer.observeVows().first().single()
                .copy(status = VowStatus.ENDED, closedDay = today, amounts = mapOf(today to 100), japa = emptyMap())
            val interrupted = readingFrom(phone) { sql ->
                if ("FROM sankalpaAmountEntity" in sql) runBlocking { writer.close(closed) }
            }

            val shown = VowsRepositoryImpl(PranaDatabase(interrupted), testStorage()).observeVows().first().single()

            assertEquals(VowStatus.ENDED, writer.observeVows().first().single().status)
            assertEquals(VowStatus.ACTIVE to 100L, shown.status to shown.total)
        } finally {
            phone.close()
            other.close()
            listOf("", "-wal", "-shm").forEach { File(file.path + it).delete() }
        }
    }

    /** [driver], with [beforeRead] called with the SQL of each query before it runs. */
    private fun readingFrom(driver: SqlDriver, beforeRead: (String) -> Unit) = object : SqlDriver by driver {
        override fun <R> executeQuery(
            identifier: Int?,
            sql: String,
            mapper: (SqlCursor) -> QueryResult<R>,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<R> {
            beforeRead(sql)
            return driver.executeQuery(identifier, sql, mapper, parameters, binders)
        }
    }

    @Test
    fun anUnknownStatus_countsAsActiveUntilTheVowIsClosed() = runTest {
        repeat(2) { vows.create(vow) }
        vows.close(vow.copy(id = 1, status = VowStatus.COMPLETED, closedDay = today))
        driver.execute(null, "UPDATE sankalpaEntity SET status = 'PAUSED'", 0)
        assertEquals(mapOf(1L to VowStatus.ENDED, 2L to VowStatus.ACTIVE), all().associate { it.id to it.status })
    }
}
