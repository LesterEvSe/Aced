package app.aced.ui

import android.text.InputType
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.aced.R

/** The keyboard must not correct the answer: that would correct the mistakes of the user. */
private val keyboard = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    imeAction = ImeAction.Done,
)

@Composable
fun AnswerField(state: TextFieldState, onSubmit: () -> Unit, takesFocus: Boolean) {
    val focus = remember { FocusRequester() }
    val label = stringResource(R.string.your_answer)
    val shape = RoundedCornerShape(Sizes.buttonCorner)

    LaunchedEffect(Unit) {
        if (takesFocus) {
            focus.requestFocus()
        }
    }

    WithoutSuggestions {
        BasicTextField(
            state = state,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = Type.exercise.copy(color = Colors.text),
            cursorBrush = SolidColor(Colors.accent),
            keyboardOptions = keyboard,
            onKeyboardAction = { onSubmit() },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .semantics { contentDescription = label },
            decorator = { field ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .heightIn(min = Sizes.mainButton)
                        .background(Colors.surface, shape)
                        .border(2.dp, Colors.accent, shape)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    if (state.text.isEmpty()) {
                        Text(label, color = Colors.quietText)
                    }

                    field()
                }
            },
        )
    }
}

/**
 * Turning off autocorrect is not enough, many keyboards still suggest words.
 * The type "visible password" turns that off, and the field is still not a password for a screen reader.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WithoutSuggestions(content: @Composable () -> Unit) {
    InterceptPlatformTextInput(
        interceptor = { request, next ->
            val changed = PlatformTextInputMethodRequest { editor ->
                val connection = request.createInputConnection(editor)

                editor.inputType = editor.inputType or
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
                    InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

                connection
            }

            next.startInputMethod(changed)
        },
        content = content,
    )
}
