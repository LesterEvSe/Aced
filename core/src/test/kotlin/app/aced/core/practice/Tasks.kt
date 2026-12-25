package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.content.json
import kotlinx.serialization.json.jsonObject

/** Its only correct answer is "right". */
internal fun gapTask(id: String, topic: String = "verb-patterns", source: String = "murphy5:53A"): Task =
    task(id, "gap", """{"accepted": ["right"]}""").copy(topic = topic, source = source)

internal fun task(id: String, type: String, details: String) = Task(
    id = id,
    module = "b2-first",
    topic = "verb-patterns",
    type = type,
    prompt = if (type == "kwt") "I am excited." else "This is ____.",
    textGap = null,
    rule = "the rule",
    source = "murphy5:53A",
    origin = "manual",
    copiedFrom = null,
    details = json(details).jsonObject,
)

/** Answers tasks and presses Next after each. */
internal fun answerTasks(practice: Practice, count: Int, answer: String = "right") = repeat(count) {
    await { practice.answer(answer) }
    await { practice.next() }
}
