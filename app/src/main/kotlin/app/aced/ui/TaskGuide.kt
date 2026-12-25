package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.format.Question

/** The id of the format of a task, as in a task file. */
val Question.formatId: String
    get() = when (this) {
        is Question.Choice -> "choice"
        is Question.Gap -> "gap"
        is Question.KeyWord -> "kwt"
    }

/**
 * How the tasks of a format work. [kwtWords] is the allowed length of a key word answer.
 * It fills the screen: the caller gives the insets and decides what [onDone] does.
 */
@Composable
fun TaskGuide(
    type: String,
    kwtWords: IntRange,
    buttonText: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Sizes.sectionSpace),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Sizes.margin),
        ) {
            Column {
                Note(typeName(type))
                Heading(stringResource(R.string.guide_title), style = Type.screenTitle)
            }

            for (block in guideBlocks(type)) {
                Block(block, kwtWords)
            }
        }

        Footer {
            MainButton(buttonText, onClick = onDone)
        }
    }
}

/** The "?" in the top bar of a task. */
@Composable
fun HelpAction(onClick: () -> Unit) {
    val label = stringResource(R.string.guide_open)

    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(Sizes.button)
            .semantics { contentDescription = label },
    ) {
        Text("?", style = Type.taskTitle, color = Colors.accent, modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable
private fun Block(block: GuideBlock, kwtWords: IntRange) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        block.title?.let { Heading(stringResource(it)) }

        // Only the key word rule has the numbers, the other texts ignore them.
        Text(stringResource(block.text, kwtWords.first, kwtWords.last))

        Card {
            block.before?.let { Text(stringResource(it), style = Type.example) }

            Example(stringResource(block.example))

            block.after?.let { Note(stringResource(it)) }

            Text(stringResource(block.answer), color = Colors.correct, style = Type.note)
        }
    }
}

/** An invented sentence, shown like the sentence of a task. */
@Composable
private fun Example(text: String) {
    val pieces = mutableListOf<TextPiece>()
    val spoken = StringBuilder()
    val gap = stringResource(R.string.gap_spoken)

    for (piece in splitMarks(text)) {
        if (piece.kind == PieceKind.KEY) {
            pieces += piece.copy(kind = PieceKind.MISTAKE)
            spoken.append(stringResource(R.string.marked_spoken, piece.text))
        } else {
            pieces += piece
            spoken.append(piece.text.replace("____", gap))
        }
    }

    PiecesText(
        pieces = pieces,
        style = Type.example,
        modifier = Modifier.semantics { contentDescription = spoken.toString() },
    )
}
