package io.github.dasomji.impulsemirror.reflection

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.GuidedAnswers
import io.github.dasomji.impulsemirror.domain.InputMethod
import io.github.dasomji.impulsemirror.domain.ReflectionCopy
import io.github.dasomji.impulsemirror.ui.components.ActionStack
import io.github.dasomji.impulsemirror.ui.components.AnswerChip
import io.github.dasomji.impulsemirror.ui.components.MirrorMark
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.components.SecondaryAction
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.launch

/**
 * The reflection screen (iOS `QuickReflectionView`): one question, answered by voice, typing or the guided
 * buttons, or skipped. With a [reachId] it is an intercept; without one it is a journal entry from a mirror.
 */
@Composable
fun QuickReflectionScreen(
    targetId: Long,
    reachId: Long?,
    container: AppContainer,
    actions: ReflectionActions,
    preview: TargetEntity? = null
) {
    // The intercept carries the app's name, so the question is on the first frame; the stored row replaces it.
    var target by remember { mutableStateOf(preview) }
    LaunchedEffect(targetId) { container.db.targets().get(targetId)?.let { target = it } }
    val t = target
    Box(Modifier.fillMaxSize().background(Im.colors.surface)) {
        if (t != null) ReflectionContent(t, reachId, container, actions)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReflectionContent(target: TargetEntity, reachId: Long?, container: AppContainer, actions: ReflectionActions) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val app = target.displayName
    val isJournal = reachId == null

    var draft by rememberSaveable { mutableStateOf("") }
    var typing by rememberSaveable { mutableStateOf(false) }
    var usedKeyboard by rememberSaveable { mutableStateOf(false) }
    var usedVoice by rememberSaveable { mutableStateOf(false) }
    var usedGuided by rememberSaveable { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf(false) }
    // Set synchronously the moment words are handed to the store, so no path writes them twice.
    var submitted by rememberSaveable { mutableStateOf(false) }
    val activity = LocalActivity.current
    var openFailed by rememberSaveable { mutableStateOf(false) }
    var reachesToday by rememberSaveable { mutableIntStateOf(0) }
    var guided by remember { mutableStateOf<GuidedAnswers?>(null) }

    val speech = remember {
        SpeechInput(context) { heard ->
            draft = if (draft.isBlank()) heard.replaceFirstChar { it.uppercase() } else "${draft.trimEnd()} $heard"
            usedVoice = true
        }
    }

    /**
     * Keeps words the user already gave when they leave without tapping Save (Back, ✕, or another reflection
     * replacing this one), as iOS does. Runs in the app scope so it outlives this screen.
     */
    fun persistDraft() {
        val text = draft
        if (submitted || saved || text.isBlank()) return
        submitted = true
        val method = InputMethod.resolve(voice = usedVoice, keyboard = usedKeyboard, guided = usedGuided).raw
        container.appScope.launch {
            if (reachId ==
                null
            ) {
                container.recorder.journal(target.id, text, method)
            } else {
                container.recorder.saveReflection(reachId, text, method)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            speech.dispose()
            if (activity?.isChangingConfigurations != true) persistDraft()
        }
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) speech.start()
    }
    val voiceTyping = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        speech.dialogResult(heard.takeIf { result.resultCode == Activity.RESULT_OK })
    }
    // The in-app engines failed on this phone: hand over to the system's own voice typing.
    LaunchedEffect(speech.state) {
        if (speech.state == SpeechInput.State.UseSystemDialog) {
            speech.dialogOpened()
            runCatching { voiceTyping.launch(speech.dialogIntent()) }.onFailure { speech.dialogResult(null) }
        }
    }

    val hasText = draft.isNotBlank()
    val showField = typing || hasText
    val listening = speech.state == SpeechInput.State.Listening
    val transcribing = speech.state == SpeechInput.State.Transcribing
    val inputMethod = InputMethod.resolve(voice = usedVoice, keyboard = usedKeyboard, guided = usedGuided).raw

    fun toggleMic() {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        when {
            listening -> speech.finish()
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED -> speech.start()
            else -> micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    /** Hands over to the guarded app; false (and a note on screen) when it can't be opened. */
    fun openTarget(): Boolean {
        container.recorder.stampExit(target.id)
        return actions.openTarget(target.packageName).also { if (!it) openFailed = true }
    }

    fun save() {
        if (submitted) return
        submitted = true
        scope.launch {
            if (isJournal) {
                container.recorder.journal(target.id, draft, inputMethod)
                actions.done()
                return@launch
            }
            container.recorder.saveReflection(reachId ?: return@launch, draft, inputMethod)
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            // Straight on to the app (ADR 0009); the count is only shown when the app can't be opened.
            if (openTarget()) return@launch
            val startOfDay = ZonedDateTime.now(
                ZoneId.systemDefault()
            ).toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            reachesToday = container.db.reaches().countSince(target.id, startOfDay)
            saved = true
        }
    }

    // Predictive back puts the phone down: it never slips through into the guarded app.
    BackHandler(enabled = guided == null) {
        speech.stop()
        persistDraft()
        if (isJournal) {
            actions.done()
        } else {
            container.recorder.stampExit(target.id)
            actions.putItDown()
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Header(micOpen = listening || transcribing, closeLabel = if (isJournal) "Close" else "Close and open $app") {
            persistDraft()
            when {
                isJournal -> actions.done()
                // ✕ continues to the app, keeping any words given (ADR 0009); Back still puts the phone down.
                openTarget() -> Unit
                else -> actions.closeToApp()
            }
        }
        if (saved) {
            Prompt(ReflectionCopy.reachedToday(app, reachesToday))
            Spacer(Modifier.weight(1f))
            ActionStack {
                SecondaryAction("See your $app mirror") {
                    container.recorder.stampExit(target.id)
                    actions.seeMirror(target.id)
                }
                if (openFailed) {
                    Text(
                        "We couldn't open $app. Your reflection is saved.",
                        style = ImType.body,
                        color = Im.colors.textSecondary,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                } else {
                    PrimaryAction("Open $app") { openTarget() }
                }
            }
            return@Column
        }
        Prompt(ReflectionCopy.prompt(app))
        // The empty space is the writing surface: a tap there opens the keyboard, as the keyboard button does.
        val canStartTyping = !showField && !listening && !transcribing
        Box(
            Modifier.weight(1f).fillMaxWidth().clickable(
                enabled = canStartTyping,
                onClickLabel = "Type instead",
                interactionSource = null,
                indication = null
            ) {
                speech.clearNotice()
                typing = true
            }
        ) {
            if (showField && !transcribing) {
                AnswerField(draft, autoFocus = typing && !hasText) {
                    draft = it
                    usedKeyboard = true
                }
            } else {
                AnimatedContent(
                    targetState = speech.state,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
                    label = "hero"
                ) { state ->
                    when (state) {
                        SpeechInput.State.Transcribing -> CircularProgressIndicator(color = Im.colors.textPrimary, strokeWidth = 2.dp)
                        SpeechInput.State.Listening -> Text("Listening…", style = ImType.label, color = Im.colors.textSecondary)
                        SpeechInput.State.NothingHeard -> Text(
                            "Sorry, couldn't catch that.",
                            style = ImType.body,
                            color = Im.colors.textSecondary
                        )
                        SpeechInput.State.Unavailable -> Text(
                            "Voice input isn't available on this phone. Type instead.",
                            style = ImType.body,
                            color = Im.colors.textSecondary
                        )
                        SpeechInput.State.Idle, SpeechInput.State.UseSystemDialog -> Spacer(Modifier.height(1.dp))
                    }
                }
            }
        }
        ActionStack {
            if (transcribing) {
                Text(
                    "Transcribing…",
                    style = ImType.label,
                    color = Im.colors.textSecondary,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
                return@ActionStack
            }
            AnimatedVisibility(!showField) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = Space.l),
                    horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom
                ) {
                    SideToggle(Icons.AutoMirrored.Outlined.Chat, "Quick Reflect: answer with buttons", visible = !listening) {
                        speech.clearNotice()
                        guided = GuidedAnswers()
                    }
                    MicDisc(listening) { toggleMic() }
                    SideToggle(Icons.Outlined.Keyboard, "Type instead", visible = !listening) {
                        speech.clearNotice()
                        typing = true
                    }
                }
            }
            if (showField && speech.isAvailable) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    IconButton(onClick = { toggleMic() }) {
                        Icon(
                            if (listening) Icons.Outlined.StopCircle else Icons.Outlined.Mic,
                            contentDescription = if (listening) "Stop recording" else "Add by speaking",
                            tint = Im.colors.textSecondary
                        )
                    }
                }
            }
            if (hasText) {
                PrimaryAction(if (isJournal) "Save to journal" else "Save Reflection") { save() }
            }
            if (!isJournal) {
                SecondaryAction("Skip & Open $app") {
                    speech.stop()
                    if (hasText) {
                        scope.launch {
                            container.recorder.saveReflection(reachId ?: return@launch, draft, inputMethod)
                            openTarget()
                        }
                    } else {
                        openTarget()
                    }
                }
            }
        }
    }

    guided?.let { answers ->
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { guided = null },
            sheetState = sheet,
            containerColor = Im.colors.surfaceRaised,
            contentColor = Im.colors.textPrimary
        ) {
            GuidedDrawer(
                app = app,
                answers = answers,
                onChoose = { option ->
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    val next = answers.choose(option)
                    if (next.isComplete) {
                        next.sentence(app)?.let {
                            draft = if (draft.isBlank()) it else "${draft.trimEnd()} $it"
                            usedGuided = true
                        }
                        guided = null
                    } else {
                        guided = next
                    }
                },
                onBack = { guided = answers.back() }
            )
        }
    }
}

@Composable
private fun Header(micOpen: Boolean, closeLabel: String, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(top = Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MirrorMark(Im.colors.textSecondary, height = 14.dp)
        Spacer(Modifier.size(6.dp))
        Text("Impulse Mirror", style = ImType.caption.copy(fontWeight = ImType.label.fontWeight), color = Im.colors.textSecondary)
        Spacer(Modifier.weight(1f))
        if (!micOpen) {
            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = Im.colors.surfaceRaised,
                contentColor = Im.colors.textPrimary,
                shadowElevation = 1.dp
            ) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = closeLabel, modifier = Modifier.size(20.dp))
                }
            }
        } else {
            Spacer(Modifier.size(44.dp))
        }
    }
}

@Composable
private fun Prompt(text: String) {
    Text(
        text,
        style = ImType.headline,
        color = Im.colors.textPrimary.copy(alpha = 0.75f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(top = Space.xl)
    )
}

@Composable
private fun AnswerField(value: String, autoFocus: Boolean, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(autoFocus) { if (autoFocus) focus.requestFocus() }
    Box(Modifier.fillMaxSize().padding(horizontal = Dimens.gutter).padding(top = 14.dp, bottom = 12.dp)) {
        if (value.isEmpty()) {
            Text(ReflectionCopy.PLACEHOLDER, style = ImType.body, color = Im.colors.textTertiary)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = ImType.body.copy(color = Im.colors.textPrimary, lineHeight = ImType.body.lineHeight * 1.15f),
            cursorBrush = SolidColor(Im.colors.cursor),
            modifier = Modifier.fillMaxSize().focusRequester(focus).semantics { contentDescription = "Your reflection" }
        )
    }
}

@Composable
private fun MicDisc(listening: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Im.colors.chip,
        contentColor = Im.colors.onChip,
        modifier = Modifier.size(104.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                if (listening) Icons.Outlined.StopCircle else Icons.Outlined.Mic,
                contentDescription = if (listening) "Stop recording" else "Record your reason",
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun SideToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, visible: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(48.dp)) {
        if (visible) {
            IconButton(onClick = onClick) {
                Icon(icon, contentDescription = label, tint = Im.colors.textSecondary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuidedDrawer(app: String, answers: GuidedAnswers, onChoose: (Int) -> Unit, onBack: () -> Unit) {
    val question = answers.current ?: return
    Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(bottom = Space.xl)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (answers.canGoBack) {
                TextButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, tint = Im.colors.textSecondary)
                    Text("Back", style = ImType.body, color = Im.colors.textSecondary)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("${answers.step + 1} of ${answers.script.size}", style = ImType.caption, color = Im.colors.textTertiary)
        }
        Text(
            question.promptText(app),
            style = ImType.headline,
            color = Im.colors.textPrimary,
            modifier = Modifier.padding(vertical = Space.m)
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            question.options.forEachIndexed { i, option ->
                AnswerChip(option.label, selected = answers.chosen.getOrNull(answers.step) == i) { onChoose(i) }
            }
        }
    }
}
