package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicGroup
import app.aced.core.content.TopicPart
import java.time.LocalDate

// The strength is a decimal number, so 0.29 * 100 can be a little less than 29.
private const val ROUNDING_ERROR = 1e-9

/** What the screens Today, Topics and Parts show. It is true for one day and one state of the log. */
data class Overview(
    val answersToday: Int,
    val dailyGoal: Int,
    val streak: Int,
    /** From Monday to today. */
    val solvedThisWeek: List<Int>,
    /** In the order of the exam. */
    val topics: List<TopicStatus>,
    /** The topics again, in their groups. */
    val groups: List<GroupStatus>,
    /** What the main button on Today would start now. */
    val nextSession: LearningSession,
    val levelTest: LevelTestStatus,
) {
    /** Null if no topic is open. */
    val weakestOpen: TopicStatus? get() = topics.filter { it.isOpen }.minByOrNull { it.strength }

    fun isTheoryDone(part: TopicPart): Boolean =
        topics.flatMap { it.parts }.any { it.part.topic == part.topic && it.part.id == part.id && it.isTheoryDone }
}

data class GroupStatus(
    val group: TopicGroup,
    /** In the order of the path, so a topic that the user knew in the level test stands last. */
    val topics: List<TopicStatus>,
    val tests: TestHistory,
) {
    /** While there is one, the last test of the group is out of date. */
    val fadingTopics: List<TopicStatus> get() = topics.filter { it.isFading }
}

data class TopicStatus(
    val topic: Topic,
    val isOpen: Boolean,
    val strength: Double,
    val grade: TopicGrade,
    /** Also true for a topic that has no grade yet. A topic that was never practised cannot fade. */
    val isFading: Boolean,
    val unseen: Int,
    val needsNewTasks: Boolean,
    /** In the order of learning. There is always at least one. */
    val parts: List<PartStatus>,
    val tests: TestHistory,
    /** Its test is done, so the path goes on with the next topic. */
    val isFinished: Boolean,
    /** It came with an import, and the user has not opened it yet. */
    val isNew: Boolean,
) {
    val learnedParts: Int get() = parts.count { it.isLearned }

    val strengthPercent: Int get() = strengthPercent(strength)
}

/** Rounded down, like every percentage in the app. */
internal fun strengthPercent(strength: Double): Int = (strength * 100 + ROUNDING_ERROR).toInt()

fun readOverview(pool: TaskPool, progress: LearningProgress, goals: DailyGoals, today: LocalDate): Overview {
    val topics = pool.module.topics.map { topic -> readStatus(topic, pool, progress, today) }

    return Overview(
        answersToday = countAnswers(pool.log, today),
        dailyGoal = goals.goalOf(today),
        streak = countStreak(pool.log, goals, today),
        solvedThisWeek = countSolvedThisWeek(pool.attempts, today),
        topics = topics,
        groups = readGroups(topics, pool, progress),
        nextSession = planSession(pool, progress, today),
        levelTest = readLevelTestStatus(progress.levelTest, pool),
    )
}

private fun readGroups(topics: List<TopicStatus>, pool: TaskPool, progress: LearningProgress): List<GroupStatus> {
    val path = findPath(pool, progress)
    val byGroup = topics.sortedBy { path.indexOf(it.topic) }.groupBy { it.topic.group }

    return pool.module.groups.map { group ->
        GroupStatus(group, byGroup[group.id].orEmpty(), readTestHistory(testOf(group), pool, progress))
    }
}

private fun readStatus(topic: Topic, pool: TaskPool, progress: LearningProgress, today: LocalDate): TopicStatus {
    val history = pool.historyOf(topic.id)
    val parts = pool.partsOf(topic.id).map { readPartStatus(it, pool, progress, today) }
    val isOpened = parts.any { it.readPercent > 0 || pool.isPractised(it.part) }

    return TopicStatus(
        topic = topic,
        isOpen = topic.id in progress.openTopics,
        strength = strength(history, topic.start, today),
        grade = gradeTopic(history, today),
        isFading = pool.isFading(topic.id, today),
        unseen = pool.countUnseen(topic.id),
        needsNewTasks = pool.needsNewTasks(topic.id),
        parts = parts,
        tests = readTestHistory(testOf(topic), pool, progress),
        isFinished = isFinished(topic, pool, progress),
        isNew = topic.id in progress.newContent.topics && !isOpened,
    )
}
