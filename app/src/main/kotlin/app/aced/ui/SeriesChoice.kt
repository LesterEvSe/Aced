package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.aced.core.content.TopicPart
import app.aced.data.LearningStore

/** The formats of the tasks that each part has, by the id of the part. */
suspend fun readTypesOfParts(learning: LearningStore, parts: List<TopicPart>): Map<String, Set<String>> {
    val pool = learning.readPool()

    return parts.associate { part -> part.id to pool.tasksOf(part).map { it.type }.toSet() }
}

/** "Any format" and every format of the exam. Null is any format. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormatChips(types: List<String>, chosen: String?, onChoose: (String?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in listOf(null) + types) {
            ChoiceChip(typeName(option), isSelected = chosen == option) { onChoose(option) }
        }
    }
}
