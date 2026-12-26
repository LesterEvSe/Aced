package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class ModuleReaderTest {
    private val file = Json.parseToJsonElement(bankFolder.resolve("b2-first/module.json").readText()).jsonObject

    @Test
    fun `a module with a mistake is refused`() {
        assertRefused("\"kwt_words\" is missing", file.without("kwt_words"))
        assertRefused("The format \"essay\" is unknown", file.with("types", json("[\"essay\"]")))
        assertRefused("The open topic \"cooking\" is unknown", file.with("open_at_start", json("[\"cooking\"]")))
        assertRefused("\"start\" is not a number", file.change("topics", 0) { it.with("start", json("\"0\"")) })
        assertRefused("A topic repeats", file.change("topics", 0) { it.with("id", json("\"prep-ing\"")) })
        assertRefused("The book of the source \"other:5\" is unknown", file.change("topics", 0) {
            it.with("sources", json("[\"other:5\"]"))
        })
    }

    @Test
    fun `the topics must stand with their groups`() {
        fun moveTo(group: String) = file.change("topics", 0) { it.with("group", json("\"$group\"")) }

        assertRefused("The group \"cooking\" is unknown", moveTo("cooking"))
        assertRefused("does not stand with its group \"past-present\"", moveTo("future"))
        assertRefused("\"group\" is missing", file.change("topics", 0) { it.without("group") })
        assertRefused("\"groups\" is missing", file.without("groups"))
        assertRefused("A group repeats", file.change("groups", 0) { it.with("id", json("\"future\"")) })
    }

    private fun assertRefused(reason: String, changed: JsonObject) {
        val error = assertFailsWith<BadContentException> { readModule(changed.toString().encodeToByteArray()) }

        assertContains(error.reason, reason)
    }
}
