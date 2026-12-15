package io.github.dasomji.impulsemirror.ui.help

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import io.github.dasomji.impulsemirror.AppInfo
import io.github.dasomji.impulsemirror.domain.CooldownWindow
import io.github.dasomji.impulsemirror.ui.components.ImCard
import io.github.dasomji.impulsemirror.ui.components.OutlineAction
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

private data class Answer(val q: String, val a: String)

private val answers = listOf(
    Answer(
        "The mirror didn't appear",
        "Check Setup & permissions first: Accessibility must say Working. If you left the app and came back within " +
            "${CooldownWindow.seconds} seconds, the mirror lets you through on purpose, the same as on iPhone. Pauses " +
            "(the zzz button) also let apps through while still counting them."
    ),
    Answer(
        "It worked, then stopped",
        "Some phones stop background services to save battery. Set Battery to Unrestricted in Setup & permissions; " +
            "on Xiaomi, Huawei, Oppo, Vivo, OnePlus and Samsung phones also follow dontkillmyapp.com for your model."
    ),
    Answer(
        "Why does it need Accessibility?",
        "It's the only way Android lets one app notice another one opening. Impulse Mirror only reads which app is " +
            "in front: never the screen, your messages or what you type. Website mirrors have their own, optional switch, " +
            "which reads the address bar in web browsers. With Firefox installed it also notices which home screen icon you " +
            "tap, to recognise Firefox's web apps."
    ),
    Answer(
        "How do website mirrors work?",
        "Add a site under Add a mirror and switch on Website access once. The mirror then appears when the site opens in " +
            "a supported browser: Chrome, Brave, Edge, Vivaldi, Firefox, DuckDuckGo, Samsung Internet and a few more. " +
            "If you mirror the browser too, only one of them asks; both are counted. A site without an icon shows its first " +
            "letter; add it again to look for one, its history stays."
    ),
    Answer(
        "What about web apps on my home screen?",
        "Open a web app once, and it shows up under Add a mirror, where it can have its own mirror. Web apps from Firefox " +
            "need Website access, and only ask when you open them from the home screen. Web apps without a mirror are " +
            "let through, even if their browser has one; to change that, open the browser's mirror and turn off Skip web apps."
    ),
    Answer(
        "Is anything sent anywhere?",
        "Your reflections and counts never leave this phone, unless you export them. The app goes online only when you " +
            "add a website: it asks that site directly whether it exists and for its icon. Spoken reflections use " +
            "Android's on-device recognizer where available."
    ),
    Answer(
        "The buttons on the reflection screen",
        "The big round button records your reason. The speech-bubble button is Quick Reflect: a few short " +
            "questions you answer with a tap. The keyboard button, or a tap on the empty space, lets you type. " +
            "Skip & Open always lets you through; the visit still counts."
    ),
    Answer(
        "What counts as a reach?",
        "Every time a mirrored app or website comes to the front from somewhere else. Switching back to it from the reflection, " +
            "the keyboard or the notification shade doesn't count twice. Entries you write on purpose are journal " +
            "entries and aren't counted."
    ),
    Answer(
        "Removing a mirror or the app",
        "Removing a mirror stops tracking but keeps its history; add it back any time. Uninstalling Impulse Mirror " +
            "deletes everything, because nothing is backed up."
    )
)

/** Help (iOS Help/), rewritten for Android: the Shortcuts guides don't apply here. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit, onSetup: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        containerColor = Im.colors.surface,
        topBar = {
            TopAppBar(
                title = { Text("Help", style = ImType.headline) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Im.colors.surface,
                    titleContentColor = Im.colors.textPrimary,
                    navigationIconContentColor = Im.colors.textPrimary
                )
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.gutter).padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            answers.forEachIndexed { i, a ->
                ImCard(if (i == 0) Modifier.padding(top = Space.s) else Modifier) {
                    Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        Text(a.q, style = ImType.label, color = Im.colors.textPrimary, modifier = Modifier.semantics { heading() })
                        Text(a.a, style = ImType.body, color = Im.colors.textSecondary)
                        if (i == 0) OutlineAction("Open Setup & permissions", onClick = onSetup)
                    }
                }
            }
            OutlineAction("Report a problem on GitHub") {
                context.startActivity(Intent(Intent.ACTION_VIEW, "${AppInfo.SOURCE_URL}/issues".toUri()))
            }
        }
    }
}
