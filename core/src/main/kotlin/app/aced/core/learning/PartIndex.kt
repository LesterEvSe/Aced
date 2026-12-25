package app.aced.core.learning

import app.aced.core.content.ExamModule
import app.aced.core.content.TopicPart
import app.aced.core.content.partWithoutTheory

/** Finds the tasks and the history of every part. An attempt names only its task, and the task names its source. */
internal class PartIndex(
    module: ExamModule,
    parts: List<TopicPart>,
    tasks: List<TaskInfo>,
    attempts: List<JudgedAttempt>,
) {
    private val byTopic: Map<String, List<TopicPart>> = readByTopic(module, parts)

    private val bySource: Map<Pair<String, String>, TopicPart> = readBySource()

    private val byTask: Map<String, TopicPart> = readByTask(tasks)

    private val tasks: Map<TopicPart, List<TaskInfo>> =
        tasks.filter { it.id in byTask }.groupBy { byTask.getValue(it.id) }

    /** A task that was deleted has no part, so its attempts are left out. */
    private val histories: Map<TopicPart, TopicHistory> = readHistories(attempts) { byTask[it.taskId] }

    val parts: List<TopicPart> = byTopic.values.flatten()

    fun partsOf(topic: String): List<TopicPart> = byTopic[topic].orEmpty()

    fun partOf(task: TaskInfo): TopicPart? = byTask[task.id]

    fun tasksOf(part: TopicPart): List<TaskInfo> = tasks[part].orEmpty()

    fun historyOf(part: TopicPart): TopicHistory = histories[part] ?: TopicHistory.EMPTY

    private fun readByTopic(module: ExamModule, parts: List<TopicPart>): Map<String, List<TopicPart>> {
        val withTheory = parts.groupBy { it.topic }

        return module.topics.associate { topic ->
            topic.id to (withTheory[topic.id] ?: listOf(partWithoutTheory(topic)))
        }
    }

    /** The topic is needed too, because two topics can use the same place of a book. */
    private fun readBySource(): Map<Pair<String, String>, TopicPart> {
        val found = mutableMapOf<Pair<String, String>, TopicPart>()

        for (part in byTopic.values.flatten()) {
            for (source in part.sources) {
                found[part.topic to source] = part
            }
        }

        return found
    }

    private fun readByTask(tasks: List<TaskInfo>): Map<String, TopicPart> {
        val found = mutableMapOf<String, TopicPart>()

        for (task in tasks) {
            // The only part of a topic has all its tasks, also those with a source that the page does not have.
            val part = partsOf(task.topic).singleOrNull() ?: bySource[task.topic to task.source] ?: continue

            found[task.id] = part
        }

        return found
    }
}
