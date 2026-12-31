package com.wanderwildwood.okiba.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.okiba.Far
import com.wanderwildwood.okiba.R
import com.wanderwildwood.okiba.UiState
import com.wanderwildwood.okiba.core.Age
import com.wanderwildwood.okiba.core.Geo
import com.wanderwildwood.okiba.core.Meter
import com.wanderwildwood.okiba.core.MeterChoice
import com.wanderwildwood.okiba.core.MeterMath
import com.wanderwildwood.okiba.core.Spot
import com.wanderwildwood.okiba.data.Settings
import com.wanderwildwood.okiba.meter.Ringing
import com.wanderwildwood.okiba.meter.problems
import java.time.ZoneId

/** The distance, the one large thing, with the direction under it and how sure the phone is. */
@Composable
internal fun FarHero(far: Far, imperial: Boolean, onAgain: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp).semantics(mergeDescendants = true) { heading() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (far.atTheSpot) {
            TextMMD(
                text = stringResource(R.string.far_here),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, lineHeight = 56.sp),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        } else {
            TextMMD(
                text = Geo.formatDistance(far.meters, imperial),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 78.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.narrowToFit(),
            )
            TextMMD(
                text = stringArrayResource(R.array.compass)[far.compass.ordinal],
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
    // How sure the phone is of where it stands, and a press to look again.
    val again = stringResource(R.string.measure_again)
    val words = if (far.accuracyMeters > 0f) {
        stringResource(R.string.far_accuracy, Geo.formatAccuracy(far.accuracyMeters, imperial)) + " · " + again
    } else again
    TextAction("$words\u00A0›", Modifier.fillMaxWidth().semantics { contentDescription = words }, onAgain)
}

/** Where the distance will stand: the question, as large, and a press on it measures. */
@Composable
internal fun AskHero(working: Boolean, onPress: () -> Unit) {
    val words = stringResource(if (working) R.string.finding else R.string.how_far)
    TextMMD(
        // The mark is for the eye; a screen reader has the words and that they can be pressed.
        text = if (working) words else "$words\u00A0›",
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, lineHeight = 56.sp),
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clickable(role = Role.Button, onClick = onPress)
            .heightIn(min = 104.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .semantics { contentDescription = words },
    )
}

/** The note, or the words that ask for one; a press opens it for writing. */
@Composable
internal fun NoteRow(note: String, onNote: () -> Unit) {
    TextMMD(
        text = note.ifBlank { stringResource(R.string.add_note) },
        style = if (note.isBlank()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onNote)
            .heightIn(min = 48.dp)
            .wrapContentHeight(Alignment.CenterVertically),
    )
}

/** How long ago the spot was marked, and when: the way to its details. */
@Composable
internal fun WhenLine(spot: Spot, now: Long, is24: Boolean, onDetails: () -> Unit) {
    val words = "${ageText(Age.of(now - spot.timeMillis))} · ${whenShort(spot.timeMillis, now, is24)}"
    TextMMD(
        text = "$words\u00A0›",
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.details), onClick = onDetails)
            .heightIn(min = 48.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .semantics { contentDescription = words },
    )
}

/** A quiet press that is only words. */
@Composable
internal fun TextAction(text: String, modifier: Modifier, onClick: () -> Unit) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight(Alignment.CenterVertically),
    )
}

/** An outlined button that grows for large type rather than cutting its words. */
@Composable
internal fun QuietButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButtonMMD(onClick = onClick, modifier = modifier.heightIn(min = 52.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
        TextMMD(text = text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

/**
 * The meter as the main page shows it: when it runs out and how long is left, and a word if
 * something would stop it ringing. A press opens the meter's page.
 */
@Composable
internal fun MeterStatus(meter: Meter, now: Long, onOpen: () -> Unit) {
    val context = LocalContext.current
    val over = meter.isOver(now)
    val atRisk = remember(now, meter) { !over && problems(context, Settings(context)) {}.isNotEmpty() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 48.dp)
            .padding(top = 12.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val line = when {
            over -> R.string.meter_ended
            MeterMath.isLaterDay(meter.endAt, now, ZoneId.systemDefault()) -> R.string.meter_ends_tomorrow
            else -> R.string.meter_ends
        }
        TextMMD(
            text = stringResource(line, Ringing.clock(context, meter.endAt)),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        if (!over) {
            TextMMD(text = lengthLeft(meter.minutesLeft(now)), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        if (atRisk) {
            TextMMD(text = stringResource(R.string.meter_may_not_ring), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

/** The parking meter, on a page of its own. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeterPage(state: UiState, onBack: () -> Unit, onStart: (MeterChoice) -> Unit, onCancel: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.meter_heading)) },
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), onBack) },
            )
        },
    ) { padding ->
        PagedColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 12.dp),
            showCutRow = true,
        ) {
            item(key = "meter") { MeterBlock(state.meter, state.now, state.warnMinutes, onStart, onCancel) }
        }
    }
}

/** The shown spot in full, Forget this spot, and the spots before it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailsPage(
    state: UiState,
    spot: Spot,
    is24: Boolean,
    onBack: () -> Unit,
    onNote: () -> Unit,
    onForget: () -> Unit,
    onShow: (Spot) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.details)) },
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), onBack) },
            )
        },
    ) { padding ->
        PagedColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 12.dp),
            showCutRow = true,
        ) {
            item(key = "spot") {
                Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    TextMMD(
                        text = ageText(Age.of(state.now - spot.timeMillis)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextMMD(text = whenText(spot.timeMillis, is24), style = MaterialTheme.typography.bodyMedium)
                    TextMMD(
                        text = Geo.formatCoordinates(spot.latitude, spot.longitude),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    if (spot.accuracyMeters > 0f) {
                        TextMMD(
                            text = stringResource(R.string.good_to, Geo.formatAccuracy(spot.accuracyMeters, state.imperial)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item(key = "note") {
                TextMMD(
                    text = spot.note.ifBlank { stringResource(R.string.add_note) },
                    style = if (spot.note.isBlank()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = onNote)
                        .heightIn(min = 48.dp)
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            }
            item(key = "forget-${spot.timeMillis}") {
                ArmedRow(
                    label = stringResource(R.string.forget),
                    armedLabel = stringResource(R.string.forget_armed),
                    onConfirmed = onForget,
                )
            }
            val others = state.history.spots.filter { it.timeMillis != spot.timeMillis }
            if (others.isNotEmpty()) {
                item(key = "earlier") {
                    TextMMD(
                        text = stringResource(R.string.earlier),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp).semantics { heading() },
                    )
                }
                items(others.size, key = { others[it].timeMillis }) { i ->
                    val s = others[i]
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onShow(s) }.padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        TextMMD(
                            text = ageText(Age.of(state.now - s.timeMillis)) + " · " + whenText(s.timeMillis, is24),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (s.note.isNotBlank()) {
                            TextMMD(text = s.note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
