package app.aced.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.aced.R

/** A screen reader says the message when it appears. */
@Composable
fun NoticeText(notice: Notice) {
    val text = when (notice) {
        is Notice.PromptCopied -> promptCopied(notice.withoutTheory)
        is Notice.NoTheory -> noTheory(notice.topics)
        is Notice.NoOpenTopic -> stringResource(R.string.no_open_topic)
        is Notice.EmptyClipboard -> stringResource(R.string.empty_clipboard)
        is Notice.TooLong -> stringResource(R.string.reply_too_long)
        is Notice.BadReply -> stringResource(R.string.bad_reply, notice.reason)
        is Notice.Added -> pluralStringResource(R.plurals.tasks_added, notice.count, notice.count)
        is Notice.Failed -> stringResource(R.string.database_problem)
        Notice.CheckCopied -> stringResource(R.string.check_prompt_copied)
    }

    Text(text, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Type.note)
}

@Composable
private fun promptCopied(withoutTheory: List<String>): String {
    val copied = stringResource(R.string.prompt_copied)

    if (withoutTheory.isEmpty()) return copied

    return copied + "\n" + noTheory(withoutTheory)
}

@Composable
private fun noTheory(topics: List<String>): String =
    stringResource(R.string.theory_first, topics.joinToString(", "))
