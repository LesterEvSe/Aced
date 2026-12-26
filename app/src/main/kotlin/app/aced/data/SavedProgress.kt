package app.aced.data

import app.aced.core.learning.LevelTest
import app.aced.core.learning.PartKey
import app.aced.core.learning.SavedTest
import app.aced.core.learning.TopicsAndParts
import app.aced.core.learning.readLevelTest
import app.aced.core.learning.readTests
import app.aced.core.learning.readTopicsAndParts
import app.aced.core.learning.writeTests

/**
 * What the user has done in one exam and what stands in the table of settings.
 * A change reads the old value first, so call it inside a transaction.
 */
internal class SavedProgress(private val decisions: DecisionDao, module: String) {
    // Another exam can have a topic with the same id.
    private val theoryDone = "theory_done:$module"
    private val levelTest = "level_test:$module"
    private val tests = "tests:$module"

    suspend fun readTheoryDone(): Set<PartKey> = readTopicsAndParts(decisions.readSetting(theoryDone)).parts

    suspend fun saveTheoryDone(parts: Set<PartKey>) = save(theoryDone, TopicsAndParts(parts = parts).toText())

    suspend fun readLevelTest(): LevelTest? = readLevelTest(decisions.readSetting(levelTest))

    suspend fun saveLevelTest(test: LevelTest) = save(levelTest, test.toText())

    suspend fun removeLevelTest() = save(levelTest, "")

    suspend fun readTests(): List<SavedTest> = readTests(decisions.readSetting(tests))

    /** The same attempts are the same test, for example after a dispute in its result. */
    suspend fun addTest(test: SavedTest) {
        val saved = readTests()

        if (saved.none { it.attempts == test.attempts }) {
            save(tests, writeTests(saved + test))
        }
    }

    private suspend fun save(name: String, value: String) = decisions.saveSetting(SettingRow(name, value))
}
