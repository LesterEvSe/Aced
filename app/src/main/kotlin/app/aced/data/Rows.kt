package app.aced.data

import app.aced.core.content.Task
import app.aced.core.content.TextGap
import app.aced.core.content.TheoryPage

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

fun TheoryPage.toRow() = TheoryRow(module, topic, sections.toString())
