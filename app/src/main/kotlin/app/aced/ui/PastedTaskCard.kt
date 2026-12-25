package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.content.ExamModule
import app.aced.core.content.Rejected
import app.aced.core.format.Question
import app.aced.core.format.findFormat
import app.aced.core.newtasks.PastedTask
import app.aced.core.newtasks.TaskCheck

/** One task of a pasted reply with its answers, and what the other model says about it. */
@Composable
fun PastedTaskCard(pasted: PastedTask, module: ExamModule, check: TaskCheck?, isOn: Boolean, onSwitch: () -> Unit) {
    val format = checkNotNull(findFormat(pasted.task.type))
    val question = format.question(pasted.task, module)
    val answers = format.correctAnswers(pasted.task)

    Card {
        TaskHeader(pasted, isOn, onSwitch)
        QuestionView(question, filled = answers.first(), style = Type.wordList, isShort = true)

        if (question is Question.Choice) {
            Note(stringResource(R.string.options, question.options.joinToString(", ")))
        }

        Note(stringResource(R.string.accepted_answers, answers.joinToString(", ")))

        if (check != null && check.isMarked) {
            CheckResult(check)
        }
    }
}

@Composable
private fun TaskHeader(pasted: PastedTask, isOn: Boolean, onSwitch: () -> Unit) {
    val label = stringResource(R.string.add_this_task, pasted.number)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch),
    ) {
        Text(
            text = stringResource(R.string.task_number, pasted.number),
            style = Type.cardTitle,
            modifier = Modifier.weight(1f),
        )

        if (pasted.isRepeated) {
            Mark(stringResource(R.string.repeated), Colors.attention, Colors.attentionBack)
        } else {
            Switch(
                checked = isOn,
                onCheckedChange = { onSwitch() },
                colors = switchColors(),
                modifier = Modifier.semantics { contentDescription = label },
            )
        }
    }
}

@Composable
private fun CheckResult(check: TaskCheck) {
    Mark(stringResource(R.string.check_this), Colors.attention, Colors.attentionBack)

    if (!check.isSolved) {
        Text(stringResource(R.string.not_solved), style = Type.note)
    }

    if (check.otherAnswers.isNotEmpty()) {
        Text(stringResource(R.string.other_answers, check.otherAnswers.joinToString(", ")), style = Type.note)
    }

    check.doubt?.let { Text(stringResource(R.string.doubt, it), style = Type.note) }
}

/** The tasks of the reply that break a rule. */
@Composable
fun RejectedCard(rejected: List<Rejected>) {
    Card {
        Heading(stringResource(R.string.rejected_tasks, rejected.size))

        for (item in rejected) {
            Text(stringResource(R.string.rejected_task, item.name, item.reason), style = Type.note)
        }
    }
}
