package app.aced.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.format.PromptPart
import app.aced.core.format.Question
import app.aced.core.format.QuestionText

private const val EMPTY_GAP = "______"

/**
 * The sentences of a task, without the answer field. Before the answer [filled] is null.
 * After it, [filled] is the main correct answer and stands in the gap.
 */
@Composable
fun QuestionView(
    question: Question,
    filled: String?,
    style: TextStyle = Type.exercise,
    /** In a list, only the sentence with the gap is shown from a long text. */
    isShort: Boolean = false,
    /** For the task that is asked now: the height in pixels, the gap is scrolled into it. */
    room: Int? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val text = question.text

        if (question is Question.KeyWord) {
            Text(question.sentence, style = style)
            KeyWord(question.keyWord)
        }

        if (text == null) {
            Sentence(question.prompt, filled, style, room)
            return@Column
        }

        val parts = if (isShort) sentenceWithGap(text.parts) else text.parts

        LongText(text.title) { Sentence(parts, filled, style) }
        Hint(question, style)
    }
}

/**
 * The long text of the task that is asked now. The current gap has a box, and it stands in the
 * middle of the [room] in pixels, also when the keyboard makes the room smaller.
 */
@Composable
fun AskedText(text: QuestionText, room: Int) {
    LongText(text.title) {
        Sentence(text.parts, filled = null, style = Type.exercise, room = room, hasBox = true)
    }
}

/** The prompt of a task with a long text: only a short hint, for example a verb. */
@Composable
fun Hint(question: Question, style: TextStyle = Type.exercise) {
    Sentence(question.prompt, filled = null, style = style)
}

@Composable
private fun KeyWord(word: String) {
    val spoken = stringResource(R.string.key_word_spoken, word)

    Text(
        text = word,
        style = Type.keyWord,
        color = Colors.ground,
        modifier = Modifier
            .background(Colors.text, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .semantics { contentDescription = spoken },
    )
}

@Composable
private fun LongText(title: String?, text: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        title?.let { Heading(it, style = Type.cardTitle) }

        text()
    }
}

/** With a [room], the sentence is scrolled so that its gap is in the middle of it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Sentence(
    parts: List<PromptPart>,
    filled: String?,
    style: TextStyle,
    room: Int? = null,
    hasBox: Boolean = false,
) {
    val pieces = readPieces(parts, filled, hasBox)
    val spoken = readSpoken(parts, filled)

    val requester = remember { BringIntoViewRequester() }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    LaunchedEffect(layout, room) {
        val shown = layout ?: return@LaunchedEffect
        val gap = shown.layoutInput.text.text.indexOf(EMPTY_GAP)

        if (room == null || gap < 0) return@LaunchedEffect

        val box = shown.getBoundingBox(gap)
        val around = ((room - box.height) / 2).coerceAtLeast(0f)

        requester.bringIntoView(Rect(box.left, box.top - around, box.right, box.bottom + around))
    }

    val description = if (spoken == null) Modifier else Modifier.semantics { contentDescription = spoken }

    PiecesText(
        pieces = pieces,
        style = style,
        modifier = description.bringIntoViewRequester(requester),
        onLayout = { layout = it },
    )
}

private fun readPieces(parts: List<PromptPart>, filled: String?, hasBox: Boolean): List<TextPiece> {
    val hasGap = parts.any { it == PromptPart.Gap }

    val gapKind = if (hasBox) PieceKind.CURRENT_GAP else PieceKind.GAP

    return parts.map { part ->
        when (part) {
            is PromptPart.Words -> TextPiece(part.text)
            is PromptPart.OtherGap -> TextPiece("(${part.number}) ____")

            PromptPart.Gap -> if (filled == null) {
                TextPiece(EMPTY_GAP, gapKind)
            } else {
                TextPiece(filled, PieceKind.KEY)
            }

            // Without a gap, the answer takes the place of the marked words.
            is PromptPart.Mistake -> if (filled != null && !hasGap) {
                TextPiece(filled, PieceKind.KEY)
            } else {
                TextPiece(part.text, PieceKind.MISTAKE)
            }
        }
    }
}

/** What a screen reader says instead of the lines and marks. Null if the text is enough. */
@Composable
private fun readSpoken(parts: List<PromptPart>, filled: String?): String? {
    val isMarked = parts.any { it !is PromptPart.Words }

    if (filled != null || !isMarked) return null

    val spoken = StringBuilder()

    for (part in parts) {
        val words = when (part) {
            is PromptPart.Words -> part.text
            is PromptPart.OtherGap -> stringResource(R.string.other_gap_spoken, part.number)
            PromptPart.Gap -> stringResource(R.string.gap_spoken)
            is PromptPart.Mistake -> stringResource(R.string.marked_spoken, part.text)
        }

        spoken.append(words)
    }

    return spoken.toString()
}
