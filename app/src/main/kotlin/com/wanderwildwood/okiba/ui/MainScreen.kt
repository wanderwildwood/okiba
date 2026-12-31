package com.wanderwildwood.okiba.ui

import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.okiba.Job
import com.wanderwildwood.okiba.Notice
import com.wanderwildwood.okiba.Say
import com.wanderwildwood.okiba.R
import com.wanderwildwood.okiba.UiState
import com.wanderwildwood.okiba.core.Age
import com.wanderwildwood.okiba.core.MeterChoice
import com.wanderwildwood.okiba.core.NOTE_MAX
import com.wanderwildwood.okiba.core.Spot
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The pages under the one title bar: the spot, its parking meter, and its details. */
private enum class Page { Main, Meter, Details }

/**
 * The main page: how far and which way, large, or before that has been asked, the note and when
 * it was marked. Mark this spot stays at the foot. The meter and the spot's details are each a
 * page of their own, one tap away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: UiState,
    onMark: () -> Unit,
    onHowFar: () -> Unit,
    onStop: () -> Unit,
    onShow: (Spot) -> Unit,
    onForget: (Spot) -> Unit,
    onUndo: () -> Unit,
    onNote: (Spot, String) -> Unit,
    onSay: (Say?) -> Unit,
    onSettings: () -> Unit,
    onStartMeter: (MeterChoice) -> Unit,
    onCancelMeter: () -> Unit,
) {
    val context = LocalContext.current
    var noteFor by remember { mutableStateOf<Spot?>(null) }
    val shown = state.history.shown
    val imperial = state.imperial
    // Read again when the configuration changes, so a clock format changed in Android's settings shows at once.
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val is24 = remember(configuration) { DateFormat.is24HourFormat(context) }

    var page by rememberSaveable { mutableStateOf(Page.Main) }

    // Showing a different spot, marking one, or a new distance starts the page over from its top.
    val list = rememberLazyListState()
    LaunchedEffect(shown?.timeMillis, state.far) { list.scrollToItem(0) }

    // Forgetting the only spot leaves no details to show.
    val at = if (page == Page.Details && shown == null) Page.Main else page
    if (at != Page.Main) BackHandler { page = Page.Main }

    when (at) {
        Page.Meter -> MeterPage(state, onBack = { page = Page.Main }, onStartMeter, onCancelMeter)
        Page.Details -> DetailsPage(
            state = state,
            spot = shown!!,
            is24 = is24,
            onBack = { page = Page.Main },
            onNote = { noteFor = shown },
            onForget = { onForget(shown); page = Page.Main },
            onShow = { onShow(it); page = Page.Main },
        )
        Page.Main -> Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBarMMD(
                    title = { TextMMD(text = stringResource(R.string.app_name)) },
                    actions = {
                        BarButton(Icons.Settings, stringResource(R.string.cd_settings), onSettings)
                    },
                )
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                PagedColumn(
                    state = list,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 12.dp),
                    showCutRow = true,
                ) {
                    state.meter?.let { meter ->
                        item(key = "meter-status") { MeterStatus(meter, state.now) { page = Page.Meter } }
                    }
                    state.notice?.let { notice ->
                        item(key = "notice") {
                            TextMMD(
                                text = stringResource(
                                    when (notice) {
                                        Notice.NoFix -> R.string.notice_no_fix
                                        Notice.LocationOff -> R.string.notice_off
                                        Notice.NeedPrecise -> R.string.notice_precise
                                    },
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                        if (notice != Notice.NoFix) {
                            // A permission refused for good has no other way back than Android's settings.
                            item(key = "notice-settings") {
                                TextMMD(
                                    text = stringResource(R.string.open_app_settings),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openAppSettings(context) }
                                        .heightIn(min = 48.dp)
                                        .wrapContentHeight(Alignment.CenterVertically),
                                )
                            }
                        }
                    }

                    if (state.undo != null) {
                        item(key = "undo") {
                            TextMMD(
                                text = stringResource(R.string.forgotten_undo),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(onClick = onUndo)
                                    .padding(top = 14.dp, bottom = 10.dp),
                            )
                        }
                    }

                    if (shown == null) {
                        item(key = "empty") {
                            TextMMD(
                                text = stringResource(R.string.empty),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                            )
                        }
                        item(key = "empty-meter") {
                            QuietButton(stringResource(R.string.meter_heading), Modifier.fillMaxWidth().padding(top = 24.dp)) { page = Page.Meter }
                        }
                    } else {
                        val working = state.working == Job.Far
                        val far = state.far?.takeIf { it.spotTime == shown.timeMillis && !working }
                        val howFar = { if (state.working == null) onHowFar() else onStop() }
                        item(key = "far") {
                            if (far != null) FarHero(far, imperial, howFar) else AskHero(working, howFar)
                        }
                        item(key = "note") { NoteRow(shown.note) { noteFor = shown } }
                        item(key = "when") { WhenLine(shown, state.now, is24) { page = Page.Details } }
                        item(key = "ways") {
                            val label = stringResource(R.string.spot_label)
                            val whenText = whenText(shown.timeMillis, is24)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QuietButton(stringResource(R.string.maps), Modifier.weight(1f)) { onSay(openInMaps(context, shown, label)) }
                                QuietButton(stringResource(R.string.meter_heading), Modifier.weight(1f)) { page = Page.Meter }
                                QuietButton(stringResource(R.string.share), Modifier.weight(1f)) {
                                    onSay(if (share(context, shown, label, whenText)) null else Say.NoShare)
                                }
                            }
                        }
                        state.say?.let { say ->
                            item(key = "say") {
                                TextMMD(
                                    text = stringResource(
                                        when (say) {
                                            Say.CopiedForMaps -> R.string.copied_for_maps
                                            Say.Copied -> R.string.copied_no_maps
                                            Say.NoMaps -> R.string.no_maps
                                            Say.NoShare -> R.string.no_share
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 10.dp),
                                )
                            }
                        }
                    }
                }
                val working = state.working
                ButtonMMD(
                    onClick = { if (working == null) onMark() else onStop() },
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp).heightIn(min = 64.dp),
                ) {
                    TextMMD(
                        text = stringResource(if (working == null) R.string.mark else R.string.finding_stop),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    noteFor?.let { spot ->
        NoteDialog(spot.note, onSave = { onNote(spot, it); noteFor = null }, onDismiss = { noteFor = null })
    }
}

@Composable
private fun NoteDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    // The field is what the dialog is for: it takes the focus as it opens, the cursor after
    // what is already written, and the keyboard comes up with it.
    var text by remember { mutableStateOf(TextFieldValue(current, TextRange(current.length))) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    EInkDialog(onDismiss = onDismiss) {
        // Asked from inside the dialog, a frame after it is drawn: the field lives in the
        // dialog's own window, which a request made from the screen beneath does not reach.
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
        TextMMD(text = stringResource(R.string.note_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        TextFieldMMD(
            value = text,
            onValueChange = { text = if (it.text.length <= NOTE_MAX) it else it.copy(text = it.text.take(NOTE_MAX), selection = TextRange(NOTE_MAX)) },
            singleLine = true,
            placeholder = { TextMMD(text = stringResource(R.string.note_hint), style = MaterialTheme.typography.labelSmall) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().focusRequester(focus).textActions(),
        )
        Spacer(Modifier.height(14.dp))
        DialogButton(stringResource(R.string.note_save), filled = true) { onSave(text.text) }
        DialogButton(stringResource(R.string.cancel)) { onDismiss() }
    }
}

/** Why the location is asked for, said before Android asks. */
@Composable
fun RationaleDialog(onAllow: () -> Unit, onDismiss: () -> Unit) {
    EInkDialog(onDismiss = onDismiss) {
        TextMMD(text = stringResource(R.string.rationale_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        TextMMD(text = stringResource(R.string.rationale), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(14.dp))
        DialogButton(stringResource(R.string.rationale_go), filled = true) { onAllow() }
        DialogButton(stringResource(R.string.cancel)) { onDismiss() }
    }
}

@Composable
internal fun ageText(age: Age): String = when (age) {
    Age.JustNow -> stringResource(R.string.age_now)
    is Age.Minutes -> stringResource(R.string.age_min, age.m)
    is Age.Hours -> if (age.m == 0) stringResource(R.string.age_h, age.h) else stringResource(R.string.age_h_min, age.h, age.m)
    is Age.Days -> if (age.h == 0) stringResource(R.string.age_d, age.d) else stringResource(R.string.age_d_h, age.d, age.h)
}

/** [whenText], or only the time for a spot marked today. */
internal fun whenShort(millis: Long, now: Long, is24: Boolean): String {
    if (!sameDay(millis, now, ZoneId.systemDefault())) return whenText(millis, is24)
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (is24) "Hm" else "hm"), locale)
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}

internal fun sameDay(a: Long, b: Long, zone: ZoneId): Boolean =
    Instant.ofEpochMilli(a).atZone(zone).toLocalDate() == Instant.ofEpochMilli(b).atZone(zone).toLocalDate()

internal fun whenText(millis: Long, is24: Boolean): String {
    // The phone's own order of day, month and time for its language, with the 12 or 24 hour
    // clock the reader chose, not an English pattern for everyone.
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, if (is24) "EEEdMMMHm" else "EEEdMMMhm")
    return DateTimeFormatter.ofPattern(pattern, locale)
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}

/** The Kompakt's own Maps, which takes no location links: a place reaches it only through its search box. */
private const val MUDITA_MAPS = "com.mudita.maps"

/**
 * Hands the spot to a maps app that takes a location link. When none does, the coordinates go to
 * the clipboard, and the phone's own Maps is opened if it is there, for one paste into its search.
 * Returns what the screen should say, or null when a maps app took the spot.
 */
private fun openInMaps(context: android.content.Context, spot: Spot, label: String): Say? {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(spot.geoUri(label))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(intent) }.isSuccess) return null
    val copied = runCatching {
        val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, spot.coordinates()))
    }.isSuccess
    if (!copied) return Say.NoMaps
    val maps = context.packageManager.getLaunchIntentForPackage(MUDITA_MAPS) ?: return Say.Copied
    // Said over Maps as it opens, since this screen is no longer the one in view.
    android.widget.Toast.makeText(context, R.string.copied_for_maps, android.widget.Toast.LENGTH_LONG).show()
    runCatching { context.startActivity(maps.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    return Say.CopiedForMaps
}

private fun share(context: android.content.Context, spot: Spot, label: String, whenText: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, spot.shareText(label, whenText))
    return runCatching {
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}
