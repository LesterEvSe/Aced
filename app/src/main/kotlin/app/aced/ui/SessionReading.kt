package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.aced.AppParts
import app.aced.R
import app.aced.core.content.findPlace
import app.aced.core.practice.PracticeState
import app.aced.data.TopicTheory

private data class PartData(val theory: TopicTheory, val readPercent: Int, val isTheoryDone: Boolean)

/** The step of a learning session where the user reads the theory of a part. */
@Composable
fun ColumnScope.SessionReading(
    state: PracticeState.Reading,
    parts: AppParts,
    model: PracticeViewModel,
    navigator: Navigator,
) {
    val part = state.part

    val reading = readWhenShown(part) {
        parts.learning.markOpened(part.topic, setOf(part.id))

        val theory = parts.learning.readTheory(part.topic)
        val progress = parts.learning.readProgress()

        PartData(theory, progress.readPercentOf(part), progress.isTheoryDone(part))
    }
    val data = reading.value

    CloseBar(navigator)

    if (data == null) {
        Box(Modifier.weight(1f).padding(Sizes.margin)) {
            if (reading.isFailed) {
                DatabaseProblem(reading::readAgain)
            }
        }
    } else {
        val content = TheoryContent(
            sections = part.findSections(data.theory.sections),
            parts = listOf(part),
            saved = mapOf(part.id to data.readPercent),
        )

        key(part) {
            TheoryPage(
                content = content,
                findPlace = parts.learning.module::findPlace,
                onRead = { partId, percent -> parts.learning.saveReading(part.topic, partId, percent) },
                modifier = Modifier.weight(1f),
                header = {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(Colors.lagoon)
                            .padding(Sizes.margin),
                    ) {
                        PageTitle(data.theory.topic.name, part)
                    }
                },
                ending = {
                    Box(Modifier.padding(Sizes.margin)) {
                        CompletedCheckbox(
                            isDone = data.isTheoryDone,
                            onChange = { isDone ->
                                reading.change { parts.learning.setTheoryDone(part.topic, setOf(part.id), isDone) }
                            },
                        )
                    }
                },
            )
        }
    }

    Footer {
        val next = state.nextStep

        if (next == null) {
            MainButton(stringResource(R.string.finish), onClick = navigator::back)
        } else {
            Note(stringResource(R.string.next_step, stepTitle(next)))
            MainButton(stringResource(R.string.go_on_to_tasks), onClick = model::startSet)
        }
    }
}
