package app.aced.data

import app.aced.core.content.Task
import app.aced.core.content.TaskText
import app.aced.core.content.TextGap
import app.aced.core.content.TheoryPage
import app.aced.core.content.TheorySection
import app.aced.core.content.readSections
import app.aced.core.learning.Attempt
import app.aced.core.practice.NewAttempt
import app.aced.core.practice.PracticeMode
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

fun Task.toRow() = TaskRow(
    id = id,
    module = module,
    topic = topic,
    type = type,
    prompt = prompt,
    textGap = textGap?.toColumns(),
    rule = rule,
    source = source,
    origin = origin,
    copiedFrom = copiedFrom,
    details = details.toString(),
)

private fun TextGap.toColumns() = TextGapColumns(text.id, text.title, text.text, number)

fun TaskRow.toTask() = Task(
    id = id,
    module = module,
    topic = topic,
    type = type,
    prompt = prompt,
    textGap = textGap?.toGap(),
    rule = rule,
    source = source,
    origin = origin,
    copiedFrom = copiedFrom,
    details = Json.parseToJsonElement(details).jsonObject,
)

private fun TextGapColumns.toGap() = TextGap(TaskText(contextId, title, text), number)

fun TheoryPage.toRow() = TheoryRow(module, topic, sections.toString())

fun TheoryRow.readSections(): List<TheorySection> = readSections(Json.parseToJsonElement(sections).jsonArray)

fun NewAttempt.toRow() = AttemptRow(
    time = time.toInstant().toEpochMilli(),
    localDate = time.toLocalDate().toString(),
    taskId = task.id,
    module = task.module,
    topic = task.topic,
    type = task.type,
    mode = mode.toText(),
    answer = answer,
    correct = correct,
    seconds = seconds,
)

private fun PracticeMode.toText(): String = when (this) {
    PracticeMode.DAILY -> "daily"
    PracticeMode.SERIES -> "series"
}

fun AttemptRow.toAttempt() = Attempt(id, LocalDate.parse(localDate), taskId, module, topic, correct)
