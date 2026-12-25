package app.aced.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

private const val MARK = "**"
private const val NO_BREAK_SPACE = '\u00A0'
private const val WORD_JOINER = '\u2060'

/** A piece of a sentence with the way it looks. */
data class TextPiece(val text: String, val kind: PieceKind = PieceKind.PLAIN)

enum class PieceKind {
    PLAIN,

    /** The grammar form that matters. */
    KEY,

    /** Marked words that the user must replace. */
    MISTAKE,

    /** The place for the answer. */
    GAP,

    /** The same in a long text, with a box, to be found among the other gaps. */
    CURRENT_GAP,
}

/** Text between "**" is the highlighted form. */
fun splitMarks(text: String): List<TextPiece> {
    val pieces = text.split(MARK).mapIndexed { index, part ->
        val kind = if (index % 2 == 1) PieceKind.KEY else PieceKind.PLAIN

        TextPiece(part, kind)
    }

    return pieces.filter { it.text.isNotEmpty() }
}

/** The same text for the eye, but no line can break inside it. */
fun keepTogether(text: String): String = buildString {
    for (letter in text) {
        append(if (letter == ' ') NO_BREAK_SPACE else letter)

        if (letter == '-' || letter == '/') {
            append(WORD_JOINER)
        }
    }
}

/** Keeps "-ing" on one line. */
private fun keepEndings(text: String): String = text.replace(" -", " -$WORD_JOINER")

@Composable
fun BookText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    PiecesText(splitMarks(text), style, modifier, color)
}

/**
 * Words after each other with commas, as one text. A word or a phrase does not break inside
 * if it fits into one line.
 */
@Composable
fun WordList(items: List<String>, style: TextStyle) {
    BoxWithConstraints {
        val measurer = rememberTextMeasurer()
        val pieces = mutableListOf<TextPiece>()

        items.forEachIndexed { index, item ->
            val marked = splitMarks(item)
            val plain = marked.joinToString("") { it.text }
            val isShort = measurer.measure(plain, style).size.width <= constraints.maxWidth

            pieces += if (isShort) marked.map { it.copy(text = keepTogether(it.text)) } else marked

            if (index < items.lastIndex) {
                pieces += TextPiece(", ")
            }
        }

        PiecesText(pieces, style)
    }
}

/**
 * Shows the pieces one after another. A highlight gets rounded corners, and it does not
 * break across two lines if it fits into one.
 */
@Composable
fun PiecesText(
    pieces: List<TextPiece>,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    onLayout: (TextLayoutResult) -> Unit = {},
) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val width = constraints.maxWidth

        val shown = pieces.map { piece ->
            if (piece.kind == PieceKind.KEY && measurer.measure(piece.text, style).size.width <= width) {
                piece.copy(text = keepTogether(piece.text))
            } else if (piece.kind == PieceKind.GAP || piece.kind == PieceKind.CURRENT_GAP) {
                piece.copy(text = keepTogether(piece.text))
            } else {
                piece.copy(text = keepEndings(piece.text))
            }
        }

        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

        Text(
            text = style(shown),
            style = style,
            color = color,
            onTextLayout = {
                layout = it
                onLayout(it)
            },
            modifier = Modifier.drawBehind { layout?.let { drawHighlights(it, shown) } },
        )
    }
}

private fun style(pieces: List<TextPiece>): AnnotatedString = buildAnnotatedString {
    for (piece in pieces) {
        val span = when (piece.kind) {
            PieceKind.PLAIN -> SpanStyle()
            PieceKind.KEY -> SpanStyle(color = Colors.keyText)
            PieceKind.MISTAKE -> SpanStyle(color = Colors.attention, textDecoration = TextDecoration.Underline)
            PieceKind.GAP -> SpanStyle(color = Colors.accent)
            PieceKind.CURRENT_GAP -> SpanStyle(color = Colors.keyText)
        }

        withStyle(span) { append(piece.text) }
    }
}

/** A rounded background behind every highlighted form, one box for every line of it. */
private fun DrawScope.drawHighlights(
    layout: TextLayoutResult,
    pieces: List<TextPiece>,
) {
    var start = 0

    for (piece in pieces) {
        val end = start + piece.text.length

        val hasBox = piece.kind == PieceKind.KEY || piece.kind == PieceKind.CURRENT_GAP

        if (hasBox && end <= layout.layoutInput.text.length) {
            for (line in layout.getLineForOffset(start)..layout.getLineForOffset(end - 1)) {
                drawHighlight(layout, line, start, end)
            }
        }

        start = end
    }
}

private fun DrawScope.drawHighlight(
    layout: TextLayoutResult,
    line: Int,
    start: Int,
    end: Int,
) {
    val first = maxOf(start, layout.getLineStart(line))
    val last = minOf(end, layout.getLineEnd(line, visibleEnd = true)) - 1

    if (last < first) return

    val left = layout.getBoundingBox(first).left - 1.dp.toPx()
    val right = layout.getBoundingBox(last).right + 1.dp.toPx()
    val top = layout.getLineTop(line) + 2.dp.toPx()
    val bottom = layout.getLineBottom(line) - 1.dp.toPx()
    val corner = Sizes.highlightCorner.toPx()

    drawRoundRect(
        color = Colors.keyBack,
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = CornerRadius(corner),
    )
}
