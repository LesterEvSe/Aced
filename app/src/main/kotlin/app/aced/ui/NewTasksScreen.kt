package app.aced.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.aced.AppParts
import app.aced.R
import app.aced.core.content.ExamModule

@Composable
fun NewTasksScreen(parts: AppParts, model: NewTasksViewModel, navigator: Navigator) {
    val ui by model.ui.collectAsState()
    val topics = readWhenShown { parts.learning.readOverview().topics.map { it.topic } }
    val module = parts.learning.module

    SubScreen(stringResource(R.string.new_tasks_title), navigator) {
        if (topics.isFailed) {
            item { DatabaseProblem(topics::readAgain) }
        }

        item { ModeChoice(ui, model) }

        if (!ui.isAuto) {
            item {
                TopicChoice(
                    groups = parts.learning.module.groups,
                    topics = topics.value.orEmpty(),
                    chosen = ui.topics,
                    onSwitch = model::switchTopic,
                )
            }
            item { FormatChoice(module.types, ui.types, onSwitch = model::switchType) }
        }

        item { CountChoice(ui.count, onChoose = model::setCount) }

        item {
            MainButton(
                text = stringResource(R.string.copy_prompt),
                onClick = model::copyPrompt,
                enabled = ui.canCopyPrompt && !ui.isBusy,
            )
        }
        notice(ui, Spot.PROMPT)

        item {
            OutlineButton(
                text = stringResource(R.string.paste_reply),
                onClick = { model.pasteReply(parts.clipboard.read()) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        notice(ui, Spot.REPLY)

        pastedTasks(ui, module, model, readClipboard = parts.clipboard::read)
    }
}

/** The tasks of the reply, the check by another model and "Add". */
private fun LazyListScope.pastedTasks(
    ui: NewTasksUi,
    module: ExamModule,
    model: NewTasksViewModel,
    readClipboard: () -> String?,
) {
    val reply = ui.reply ?: return

    item { Heading(stringResource(R.string.tasks_from_reply)) }

    items(reply.tasks, key = { it.number }) { pasted ->
        PastedTaskCard(
            pasted = pasted,
            module = module,
            check = ui.checks[pasted.number],
            isOn = pasted.number !in ui.off,
            onSwitch = { model.switchTask(pasted.number) },
        )
    }

    if (reply.rejected.isNotEmpty()) {
        item { RejectedCard(reply.rejected) }
    }

    if (ui.newTasks.isEmpty()) {
        item { Message(stringResource(R.string.nothing_new)) }
        return
    }

    item {
        QuietButton(
            text = stringResource(R.string.copy_check_prompt),
            onClick = model::copyCheckPrompt,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item {
        OutlineButton(
            text = stringResource(R.string.paste_check),
            onClick = { model.pasteCheck(readClipboard()) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    notice(ui, Spot.CHECK)

    item {
        val count = ui.chosenTasks.size

        MainButton(
            text = pluralStringResource(R.plurals.add_tasks, count, count),
            onClick = model::add,
            enabled = count > 0 && !ui.isBusy,
        )
    }
}

private fun LazyListScope.notice(ui: NewTasksUi, spot: Spot) {
    val notice = ui.notice ?: return

    if (notice.spot == spot) {
        item { NoticeText(notice) }
    }
}
