package app.aced.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import app.aced.AppParts
import app.aced.R
import app.aced.core.format.PromptPart
import app.aced.core.format.Question
import app.aced.core.practice.PracticeRequest
import app.aced.core.practice.PracticeState
import app.aced.core.practice.Progress

private const val SERIES_SIZE = 10

/** From this scale of the system text, some rows and columns change. */
const val LARGE_FONT = 1.3f

/** A running practice: the task, its result and the result of the set. Closing it asks nothing. */
@Composable
fun ExerciseScreen(
    screen: Screen.Exercise,
    model: PracticeViewModel,
    navigator: Navigator,
    parts: AppParts,
) {
    val ui by model.ui.collectAsState()

    LaunchedEffect(screen.session) { model.open(screen.session, screen.request) }

    val explained = readWhenShown(screen.session) { parts.learning.readExplainedTypes() }

    // The time of a task counts only while it is on the screen.
    LifecycleStartEffect(model) {
        model.show()
        onStopOrDispose { model.hide() }
    }

    // Until the new practice is there, nothing of the old one is shown.
    if (ui.session != screen.session) return

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val state = ui.state) {
            PracticeState.Starting -> Starting(ui.isFailed, model, navigator)
            PracticeState.NoTasks -> NoTasks(screen.request, parts, navigator, onRetry = model::startSet)
            is PracticeState.Reading -> SessionReading(state, parts, model, navigator)
            is PracticeState.Asking -> {
                // A new task starts at the top and with a new field.
                key(state.progress) {
                    Task(state, screen.request, ui.isFailed, explained, model, navigator, parts)
                }
            }
            is PracticeState.Answered -> key(state.progress) { Answered(state, ui.isFailed, model, navigator) }
            is PracticeState.SetDone -> SetResult(state, screen.request, ui.isFailed, model, navigator, parts)
        }
    }
}

@Composable
private fun ColumnScope.Starting(isFailed: Boolean, model: PracticeViewModel, navigator: Navigator) {
    CloseBar(navigator)

    if (isFailed) {
        Box(Modifier.padding(Sizes.margin)) { DatabaseProblem(onRetry = model::startSet) }
    }
}

/** The task, or before the first task of its format and after "?" the explanation. */
@Composable
private fun ColumnScope.Task(
    state: PracticeState.Asking,
    request: PracticeRequest,
    isFailed: Boolean,
    explained: Reading<Set<String>>,
    model: PracticeViewModel,
    navigator: Navigator,
    parts: AppParts,
) {
    val type = state.question.formatId
    var isHelpOpen by rememberSaveable { mutableStateOf(false) }
    var isStarted by rememberSaveable { mutableStateOf(false) }
    val types = explained.value

    // Not the task for a moment and then the explanation.
    if (types == null && !explained.isFailed) {
        CloseBar(navigator, state.progress)
        return
    }

    val isFirst = types != null && type !in types && !isStarted

    if (!isFirst && !isHelpOpen) {
        Asking(state, request, isFailed, model, navigator, onHelp = { isHelpOpen = true })
        return
    }

    DisposableEffect(model) {
        model.cover()
        onDispose { model.uncover() }
    }

    BackHandler(enabled = !isFirst) { isHelpOpen = false }

    CloseBar(navigator, state.progress)

    TaskGuide(
        type = type,
        kwtWords = parts.learning.module.kwtWords,
        buttonText = stringResource(if (isFirst) R.string.guide_start else R.string.guide_back),
        onDone = {
            isHelpOpen = false

            if (isFirst) {
                isStarted = true
                explained.change { parts.learning.saveExplainedType(type) }
            }
        },
        modifier = Modifier.weight(1f),
    )
}

@Composable
fun CloseBar(navigator: Navigator, progress: Progress? = null, onHelp: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(start = 8.dp, end = Sizes.margin, top = 8.dp),
    ) {
        IconAction(R.drawable.ic_close, R.string.leave_session, navigator::back)

        if (progress != null) {
            ProgressLine(progress, Modifier.weight(1f))
            Text(stringResource(R.string.progress, progress.number, progress.all), style = Type.smallMark)
        }

        if (onHelp != null) {
            HelpAction(onHelp)
        }
    }
}

@Composable
private fun ProgressLine(progress: Progress, modifier: Modifier) {
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier
            .height(8.dp)
            .background(Colors.surface, shape),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.number.toFloat() / progress.all)
                .fillMaxHeight()
                .background(Colors.accent, shape),
        )
    }
}

/** The part of the screen that scrolls. The buttons below it stay above the keyboard. */
@Composable
fun ColumnScope.ScrollingPart(content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Sizes.margin, vertical = 16.dp),
        content = content,
    )
}

@Composable
fun Footer(content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(horizontal = Sizes.margin, vertical = 12.dp),
        content = content,
    )
}

@Composable
private fun ColumnScope.Asking(
    state: PracticeState.Asking,
    request: PracticeRequest,
    isFailed: Boolean,
    model: PracticeViewModel,
    navigator: Navigator,
    onHelp: () -> Unit,
) {
    val question = state.question
    val canSubmit = model.draft.text.isNotBlank()

    CloseBar(navigator, state.progress, onHelp)

    val text = question.text

    // The height that is left above the buttons, also above the keyboard. The gap is scrolled into it.
    BoxWithConstraints(Modifier.weight(1f)) {
        val room = constraints.maxHeight

        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Sizes.margin, vertical = 8.dp),
        ) {
            ShortSetNote(state.progress, request)
            Instruction(question)

            if (text == null) {
                QuestionView(question, filled = null, room = room)
                Options(question, model)
            } else {
                // The hint and the options stand below the text, so that they are always visible.
                AskedText(text, room)
            }
        }
    }

    Footer {
        if (isFailed) {
            Text(stringResource(R.string.answer_not_saved), color = Colors.wrong, style = Type.note)
        }

        if (text != null) {
            Hint(question)
            Options(question, model)
        }

        // With a long text and large letters, a row leaves room for the gap above the keyboard.
        val isLargeFont = LocalDensity.current.fontScale > LARGE_FONT
        val isInRow = text != null && isLargeFont && question !is Question.Choice

        if (isInRow) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Field(question, model, Modifier.weight(1f))
                CheckButton(model, canSubmit, Modifier.width(IntrinsicSize.Max))
            }
        } else {
            Field(question, model)
            CheckButton(model, canSubmit)
        }
    }
}

/** Nothing for a task with options. */
@Composable
private fun Field(question: Question, model: PracticeViewModel, modifier: Modifier = Modifier) {
    if (question is Question.Choice) return

    Box(modifier) {
        AnswerField(
            state = model.draft,
            onSubmit = model::answer,
            takesFocus = question.text == null,
        )
    }
}

@Composable
private fun CheckButton(model: PracticeViewModel, isEnabled: Boolean, modifier: Modifier = Modifier) {
    MainButton(stringResource(R.string.check), onClick = model::answer, modifier = modifier, enabled = isEnabled)
}

/** Says why the set has fewer tasks than the user asked for. */
@Composable
private fun ShortSetNote(progress: Progress, request: PracticeRequest) {
    val asked = when (request) {
        is PracticeRequest.Daily -> request.size
        is PracticeRequest.OneTopic -> SERIES_SIZE
        PracticeRequest.Learning, PracticeRequest.LevelTest, is PracticeRequest.Test -> return
    }

    if (progress.number == 1 && progress.all < asked) {
        Note(pluralStringResource(R.plurals.short_set, progress.all, progress.all, asked))
    }
}

@Composable
private fun Instruction(question: Question) {
    val title = when (question) {
        is Question.Choice -> R.string.title_choice
        is Question.Gap -> if (hasGap(question)) R.string.title_gap else R.string.title_mistake
        is Question.KeyWord -> R.string.title_key_word
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Heading(stringResource(title), style = Type.taskTitle)

        if (question is Question.KeyWord) {
            Note(stringResource(R.string.key_word_rules, question.words.first, question.words.last))
        }
    }
}

/** Without a gap, the marked words must be replaced. */
private fun hasGap(question: Question): Boolean =
    question.text != null || PromptPart.Gap in question.prompt

/** Nothing for a task without options. */
@Composable
private fun Options(question: Question, model: PracticeViewModel) {
    if (question !is Question.Choice) return

    val chosen = model.draft.text.toString()
    val shape = RoundedCornerShape(Sizes.buttonCorner)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.selectableGroup()) {
        for (option in question.options) {
            val isChosen = option == chosen
            val border = if (isChosen) Colors.accent else Colors.line
            val back = if (isChosen) Colors.keyBack else Colors.surface

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.button)
                    .background(back, shape)
                    .border(2.dp, border, shape)
                    .selectable(selected = isChosen, role = Role.RadioButton, onClick = { model.draft.setTextAndPlaceCursorAtEnd(option) })
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(option, style = Type.example)
            }
        }
    }
}
