package app.aced.core.content

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks the real files in bank/, which are built into the app. */
class BankTest {
    private val moduleFolders = bankFolder.listFiles(File::isDirectory).orEmpty().toList()

    @Test
    fun `every module can be read and has the name of its folder`() {
        assertTrue(moduleFolders.isNotEmpty())

        for (folder in moduleFolders) {
            val module = checkNotNull(bankModules.find(folder.name)) { "${folder.name} has no module.json" }
            assertEquals(folder.name, module.id)
        }
    }

    @Test
    fun `every task file is correct`() {
        val ids = mutableListOf<String>()

        for (folder in moduleFolders) {
            for (file in taskFiles(folder)) {
                val problems = findProblems(file.readBytes(), folder.name)
                assertEquals(emptyList(), problems, file.path)

                ids += reader.read(file.readBytes()).tasks.map { it.id }
            }
        }

        assertEquals(ids.toSet().size, ids.size, "An id repeats in two files")
    }

    @Test
    fun `the check finds a task from a book and a task of another module`() {
        val sample = readSample("sample-bank.json")
        val fromBook = sample.change("exercises", 0) {
            it.with("origin", json("\"book\"")).with("copied_from", json("\"murphy5:54.1/1\""))
        }

        assertEquals(emptyList(), findProblems(sample.toString().encodeToByteArray(), "b2-first"))
        assertContains(findProblems(fromBook.toString().encodeToByteArray(), "b2-first"), "sample-01 is from a book")
        assertContains(findProblems(sample.toString().encodeToByteArray(), "other"), "sample-01 is in a wrong folder")
    }

    @Test
    fun `B2 First has the topics of the plan`() {
        val module = checkNotNull(bankModules.find("b2-first"))
        val starts = module.topics.associate { it.id to it.start }

        assertEquals(33, module.topics.size)
        assertEquals(listOf("choice", "gap", "kwt"), module.types)
        assertEquals(2..5, module.kwtWords)
        assertEquals(listOf("present-tenses"), module.openAtStart)
        assertEquals(0.0, starts["verb-patterns"])
        assertEquals(1.5, starts["prep-ing"])
        assertEquals(0.5, starts["wish-unreal"])
        assertEquals(2.0, starts["tenses"])
    }

    /** Section 9 of the plan. This order is the path from basic to hard. */
    @Test
    fun `the topics of B2 First stand in their groups`() {
        val module = checkNotNull(bankModules.find("b2-first"))

        val expected = mapOf(
            "past-present" to listOf("present-tenses", "tenses", "used-to", "aux-tags-indirect"),
            "future" to listOf("future-basics", "future"),
            "modals" to listOf("modals", "modal-perfect"),
            "nouns" to listOf("countability", "articles", "quantifiers", "pronouns-there-it", "sv-agreement"),
            "describing" to listOf("adjectives-adverbs", "word-order", "so-such-comparatives", "like-as"),
            "ing-to" to listOf("verb-patterns", "prep-ing"),
            "passive" to listOf("passive", "causative"),
            "conditions" to listOf("conditionals", "wish-unreal"),
            "sentences" to listOf("reported", "relative", "linkers", "negatives-inversion"),
            "prepositions" to listOf("time-place", "dep-prepositions"),
            "vocabulary" to listOf("word-formation", "phrasal-verbs", "collocations", "word-contrast"),
        )

        assertEquals(expected.keys.toList(), module.groups.map { it.id })
        assertEquals(expected, module.groups.associate { group -> group.id to module.topicsOf(group.id).map { it.id } })
        assertEquals(expected.values.flatten(), module.topics.map { it.id })
        assertEquals("Present and past", module.groups.first().name)
    }

    private fun taskFiles(folder: File): List<File> {
        val files = folder.walk().filter { it.isFile }

        return files.filter { it.name != "module.json" }.toList()
    }

    private fun findProblems(file: ByteArray, folder: String): List<String> {
        val content = reader.read(file)
        val problems = content.rejected.map { "${it.name}: ${it.reason}" }.toMutableList()

        for (task in content.tasks) {
            if (task.origin == "book") {
                problems += "${task.id} is from a book"
            }

            if (task.module != folder) {
                problems += "${task.id} is in a wrong folder"
            }
        }

        // Theory is always text of a book, so it can never be here.
        problems += content.pages.map { "${it.topic} is theory" }

        return problems
    }
}
