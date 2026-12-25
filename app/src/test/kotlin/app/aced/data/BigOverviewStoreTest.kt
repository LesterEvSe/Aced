package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.random.Random
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val MOST_MILLIS = 2_000
private const val PARTS_IN_TOPIC = 5
private const val SECTIONS_IN_PART = 3
private const val TASK_COUNT = 4_000
private const val ANSWER_COUNT = 5_000

/** As much as on the phone of the user: all topics with their theory in one file. The times are printed. */
@RunWith(RobolectricTestRunner::class)
class BigOverviewStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val modules = AssetModules(context.assets)
    private val module = modules.findFirst()
    private val random = Random(1)

    @Test
    fun `4,000 tasks and 5,000 answers are imported from one file and shown fast enough`() = runBlocking<Unit> {
        val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
        val file = makeFile().toString().encodeToByteArray()

        val importing = measureTimeMillis {
            val result = Importer(ContentReader(modules), database).import(file)

            assertEquals(ImportResult(TASK_COUNT, 0, module.topics.size, emptyList()), result)
        }

        addAnswers(database)
        val store = LearningStore(database, module) { LAST_DAY.atTime(LocalTime.NOON).atZone(ZoneOffset.UTC) }
        val times = List(6) { measureTimeMillis { store.readOverview() } }

        println("One file with ${file.size / 1024} KB: imported in $importing ms")
        println("Overview with $TASK_COUNT tasks and $ANSWER_COUNT answers: $times ms")
        assertTrue(times.max() < MOST_MILLIS)

        val overview = store.readOverview()
        assertEquals(module.topics.size * PARTS_IN_TOPIC, overview.topics.sumOf { it.parts.size })
        assertEquals(TASK_COUNT, overview.topics.sumOf { topic -> topic.parts.sumOf { it.tasks } })

        database.close()
    }

    private suspend fun addAnswers(database: AcedDatabase) {
        repeat(ANSWER_COUNT) { number ->
            val task = random.nextInt(TASK_COUNT)
            val day = LAST_DAY.minusDays((ANSWER_COUNT - number) / 100L)

            database.attempts().add(
                AttemptRow(
                    time = number.toLong(),
                    localDate = day.toString(),
                    taskId = "task-$task",
                    module = module.id,
                    topic = topicOf(task),
                    type = "gap",
                    mode = "daily",
                    answer = "hides",
                    correct = random.nextInt(4) > 0,
                    seconds = 9,
                ),
            )
        }
    }

    private fun topicOf(task: Int): String = module.topics[task % module.topics.size].id

    private fun makeFile(): JsonObject = buildJsonObject {
        put("schema", 1)
        put("module", module.id)
        put("bank_id", "big")
        put("made_by", "test")
        putJsonArray("checked_by") {}
        put("theory", JsonArray(module.topics.map { makePage(it.id) }))
        put("exercises", JsonArray(List(TASK_COUNT, ::makeTask)))
    }

    private fun makePage(topic: String): JsonObject = buildJsonObject {
        val places = List(PARTS_IN_TOPIC) { part -> List(SECTIONS_IN_PART) { "example-book:p$part#${it + 2}" } }

        put("topic", topic)
        put("sections", JsonArray(places.flatten().map(::makeSection)))

        putJsonArray("parts") {
            for ((number, sources) in places.withIndex()) {
                addJsonObject {
                    put("title", "Part $number")
                    putJsonArray("sources") { sources.forEach { add(it) } }
                }
            }
        }
    }

    /** About as long as a real one. */
    private fun makeSection(source: String): JsonObject = buildJsonObject {
        val sentences = List(20) { "Invented sentence number ${random.nextInt()} is **hiding** here again." }

        put("title", "Section")
        put("source", source)
        put("page", 1)
        put("blocks", buildJsonArray {
            addJsonObject {
                put("kind", "examples")
                putJsonArray("items") { sentences.forEach { add(it) } }
            }
        })
    }

    private fun makeTask(number: Int): JsonObject = buildJsonObject {
        val part = number / module.topics.size % PARTS_IN_TOPIC

        put("id", "task-$number")
        put("topic", topicOf(number))
        put("type", "gap")
        put("prompt", "My uncle ____ (hide) key number $number, and nobody in our house knows where it is.")
        putJsonArray("accepted") { add("hides") }
        put("rule", "The present simple for something that happens again and again")
        put("source", "example-book:p$part#2")
        put("origin", "manual")
        put("comment", "x".repeat(400))
    }
}
