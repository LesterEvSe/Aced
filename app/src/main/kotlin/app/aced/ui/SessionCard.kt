package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.LearningSession
import app.aced.core.learning.SessionStep

/** The main button of Today with the steps that it starts. */
@Composable
fun SessionCard(
    session: LearningSession,
    isTheoryDone: Boolean,
    onStart: () -> Unit,
    onTheoryDone: (Boolean) -> Unit,
    onRead: () -> Unit,
) {
    Card {
        Column {
            Heading(stringResource(R.string.learning_session), style = Type.cardTitle)
            Note(stringResource(R.string.session_time))
        }

        session.topic?.let { topic ->
            val label = if (session.opensTopic) R.string.session_new_topic else R.string.session_topic

            Text(stringResource(label, topic.name), style = Type.note)
        }

        val hasRead = session.steps.any { it is SessionStep.Read }

        for ((index, step) in session.steps.withIndex()) {
            Step(number = index + 1, step = step, hasRead = hasRead)
        }

        if (session.part?.hasTheory == true) {
            Theory(isTheoryDone, onTheoryDone, onRead)
        }

        MainButton(stringResource(R.string.start_session), onClick = onStart)
    }
}

/** The user decides if the theory comes before the tasks. */
@Composable
private fun Theory(isDone: Boolean, onDone: (Boolean) -> Unit, onRead: () -> Unit) {
    Column {
        if (isDone) {
            Note(stringResource(R.string.only_tasks_completed))
            LinkButton(stringResource(R.string.read_theory_again), onRead, Colors.accent)
        }

        TheoryDoneLink(isDone, onDone)
    }
}

/** With this mark a session starts with the tasks. */
@Composable
fun TheoryDoneLink(isDone: Boolean, onChange: (Boolean) -> Unit) {
    val text = if (isDone) R.string.theory_not_completed else R.string.theory_completed

    LinkButton(stringResource(text), onClick = { onChange(!isDone) }, color = Colors.accent)
}

@Composable
private fun Step(number: Int, step: SessionStep, hasRead: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.semantics(mergeDescendants = true) { },
    ) {
        Text(number.toString(), color = Colors.accent, style = Type.heading)

        Column(Modifier.weight(1f)) {
            Text(stepTitle(step))
            stepDetail(step, hasRead)?.let { Note(it) }
        }
    }
}

/** What a step is, in one line. */
@Composable
fun stepTitle(step: SessionStep): String = when (step) {
    is SessionStep.Repeat -> pluralStringResource(R.plurals.step_repeat, step.tasks, step.tasks)
    is SessionStep.Read -> stringResource(R.string.step_read, step.part.title)
    is SessionStep.Practise -> pluralStringResource(R.plurals.step_practise, step.tasks, step.tasks)
    is SessionStep.Mixed -> stringResource(R.string.step_mixed, step.topic.name)
    is SessionStep.Weak -> pluralStringResource(R.plurals.step_weak, step.tasks, step.tasks)
}

@Composable
private fun stepDetail(step: SessionStep, hasRead: Boolean): String? = when (step) {
    is SessionStep.Read -> pluralStringResource(R.plurals.minutes_to_read, step.part.minutes, step.part.minutes)
    // Without a step of reading, the name of the part stands here.
    is SessionStep.Practise -> practiceDetail(step, hasRead)
    is SessionStep.Mixed -> pluralStringResource(R.plurals.mixed_tasks, step.tasks, step.tasks)
    is SessionStep.Repeat, is SessionStep.Weak -> null
}

@Composable
private fun practiceDetail(step: SessionStep.Practise, hasRead: Boolean): String? {
    val title = step.part.title.takeUnless { hasRead }

    if (step.fromEarlier == 0) return title

    val earlier = pluralStringResource(R.plurals.from_earlier_parts, step.fromEarlier, step.fromEarlier)

    return if (title == null) earlier else stringResource(R.string.two_facts, title, earlier)
}
