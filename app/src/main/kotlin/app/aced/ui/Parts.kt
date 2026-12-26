package app.aced.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.aced.R

// Small pieces that several screens use.

private val buttonShape = RoundedCornerShape(Sizes.buttonCorner)
private val buttonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

/** The status bar and the camera cutout, which can be higher than the status bar. */
@Composable
fun topInsets(): WindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)

/** The main button of a screen. */
@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = buttonShape,
        contentPadding = buttonPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = Colors.main,
            contentColor = Colors.strongText,
            disabledContainerColor = Colors.surface,
            disabledContentColor = Colors.quietText,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.mainButton),
    ) {
        Text(text, style = Type.mainButton, textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = buttonShape,
        contentPadding = buttonPadding,
        colors = ButtonDefaults.buttonColors(containerColor = Colors.surface, contentColor = Colors.accent),
        modifier = modifier.heightIn(min = Sizes.button),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** A button on a card. */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = buttonShape,
        contentPadding = buttonPadding,
        border = BorderStroke(1.5.dp, Colors.quietOutline),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Colors.accent),
        modifier = modifier.heightIn(min = Sizes.button),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** An underlined text that can be pressed. */
@Composable
fun LinkButton(text: String, onClick: () -> Unit, color: Color = Colors.quietText, modifier: Modifier = Modifier) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
        shape = buttonShape,
        modifier = modifier.heightIn(min = Sizes.touch),
    ) {
        Text(text, color = color, style = Type.note, textDecoration = TextDecoration.Underline)
    }
}

@Composable
fun IconAction(icon: Int, label: Int, onClick: () -> Unit, tint: Color = Colors.text) {
    IconButton(onClick = onClick, modifier = Modifier.size(Sizes.button)) {
        Icon(painterResource(icon), contentDescription = stringResource(label), tint = tint)
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(Colors.surface, RoundedCornerShape(Sizes.cardCorner))
            .padding(Sizes.cardSpace),
        content = content,
    )
}

/** One of several options that can be switched on. */
@Composable
fun ChoiceChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(text) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Colors.keyBack,
            selectedLabelColor = Colors.strongText,
        ),
    )
}

@Composable
fun switchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = Colors.strongText,
    checkedTrackColor = Colors.switchOn,
    uncheckedThumbColor = Colors.strongText,
    uncheckedTrackColor = Colors.switchOff,
    uncheckedBorderColor = Color.Transparent,
)

/** The name of a format. Null stands for any format. */
@Composable
fun typeName(type: String?): String = when (type) {
    null -> stringResource(R.string.type_any)
    "choice" -> stringResource(R.string.type_choice)
    "gap" -> stringResource(R.string.type_gap)
    "kwt" -> stringResource(R.string.type_kwt)
    else -> type
}

/** A short word on a coloured background, for example a grade or "needs tasks". */
@Composable
fun Mark(text: String, color: Color, back: Color) {
    Box(
        Modifier
            .background(back, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 1.dp),
    ) {
        Text(text, color = color, style = Type.smallMark)
    }
}

/** A title that a screen reader can jump to. */
@Composable
fun Heading(text: String, modifier: Modifier = Modifier, style: TextStyle = Type.heading) {
    Text(text, style = style, modifier = modifier.semantics { heading() })
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = Colors.quietText, style = Type.note)
}

/** An empty screen or a problem, and what to do about it. */
@Composable
fun Message(text: String, button: String? = null, onClick: () -> Unit = {}) {
    Card {
        Text(text)

        if (button != null) {
            OutlineButton(button, onClick, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun DatabaseProblem(onRetry: () -> Unit) {
    Message(stringResource(R.string.database_problem), stringResource(R.string.try_again), onRetry)
}
