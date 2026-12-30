package dev.martinvergara.shoebox.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Page { Home, Key, Log, Look, Licenses }

/** Name, what it does and what leaves the phone for it. */
private data class About(val icon: ImageVector, val name: Int, val does: Int, val sends: Int)

private fun about(f: Function) = when (f) {
    Function.Titles -> About(Icons.Outlined.Title, R.string.f_titles, R.string.f_titles_does, R.string.sends_text)
    Function.Sort -> About(Icons.AutoMirrored.Outlined.Label, R.string.f_sort, R.string.f_sort_does, R.string.sends_sort)
    Function.Receipts -> About(Icons.Outlined.ReceiptLong, R.string.f_receipts, R.string.f_receipts_does, R.string.sends_receipts)
    Function.Events -> About(Icons.Outlined.Event, R.string.f_events, R.string.f_events_does, R.string.sends_events)
    Function.Ask -> About(Icons.Outlined.QuestionAnswer, R.string.f_ask, R.string.f_ask_does, R.string.sends_ask)
    Function.Describe -> About(Icons.Outlined.Image, R.string.f_describe, R.string.f_describe_does, R.string.sends_image)
    Function.Format -> About(Icons.Outlined.NoteAdd, R.string.f_format, R.string.f_format_does, R.string.sends_one)
    Function.Translate -> About(Icons.Outlined.Translate, R.string.f_translate, R.string.f_translate_does, R.string.sends_one)
    Function.Collections -> About(Icons.Outlined.CollectionsBookmark, R.string.f_collections, R.string.f_collections_does, R.string.sends_titles)
}

fun dollars(micros: Long): String = "US$" + String.format(Locale.getDefault(), if (micros in 1..9_999) "%.4f" else "%.2f", micros / 1_000_000.0)

private fun open(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

@Composable
fun App(store: Store, state: State) {
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    BackHandler(page != Page.Home) { page = if (page == Page.Licenses) Page.Look else Page.Home }
    // Dark icons over a light screen and the other way around, also when the theme is chosen here
    val dark = MaterialTheme.colorScheme.surface.red < 0.5f
    val activity = LocalActivity.current as? AppCompatActivity
    androidx.compose.runtime.LaunchedEffect(dark) {
        val style = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
        activity?.enableEdgeToEdge(style, style)
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        AnimatedContent(
            page,
            transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.95f)) togetherWith fadeOut(tween(120)) },
            label = "page",
        ) {
            when (it) {
                Page.Home -> Home(store, state) { to -> page = to }
                Page.Key -> KeyPage(store, state) { page = Page.Home }
                Page.Log -> LogPage(store, state) { page = Page.Home }
                Page.Look -> Look(store, state, { page = Page.Licenses }) { page = Page.Home }
                Page.Licenses -> Licenses(state) { page = Page.Look }
            }
        }
    }
}

/** Content that rests at the bottom, near the thumb, over a bar with the actions. */
@Composable
private fun Screen(title: String, compact: Boolean, bar: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).statusBarsPadding().widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp, Alignment.Bottom),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            content()
        }
        Bar(bar)
    }
}

@Composable
private fun Bar(content: @Composable RowScope.() -> Unit) = Surface(color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { content() }
}

@Composable
private fun Heading(text: Int) {
    HorizontalDivider(Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurface)
    Text(stringResource(text), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
}

@Composable
private fun Quiet(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Solid(text: Int, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.heightIn(min = 56.dp), enabled, shape = MaterialTheme.shapes.small) { Text(stringResource(text)) }

@Composable
private fun BarIcon(icon: ImageVector, label: Int, onClick: () -> Unit) = IconButton(onClick, Modifier.size(56.dp)) { Icon(icon, stringResource(label)) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Home(store: Store, state: State, go: (Page) -> Unit) {
    val context = LocalContext.current
    var asking by remember { mutableStateOf<Function?>(null) }
    Screen("Shoebox AI", state.compact, bar = {
        BarIcon(Icons.Outlined.Tune, R.string.look) { go(Page.Look) }
        BarIcon(Icons.Outlined.History, R.string.log) { go(Page.Log) }
        if (state.hasKey) BarIcon(Icons.Outlined.Key, R.string.key) { go(Page.Key) }
        Box(Modifier.weight(1f)) {
            val shoebox = context.packageManager.getLaunchIntentForPackage("dev.martinvergara.capturas" + if (BuildConfig.TESTABLE) ".debug" else "")
            when {
                !state.hasKey -> Solid(R.string.key_add, Modifier.fillMaxWidth()) { go(Page.Key) }
                shoebox == null -> Solid(R.string.get_shoebox, Modifier.fillMaxWidth()) { open(context, "https://github.com/KbzonZito/screenshot_organizer/releases") }
                else -> Solid(R.string.open_shoebox, Modifier.fillMaxWidth()) { context.startActivity(shoebox) }
            }
        }
    }) {
        Text(stringResource(R.string.what))
        if (!state.hasKey) Quiet(stringResource(R.string.start))
        Heading(R.string.functions)
        Quiet(stringResource(R.string.functions_body))
        Column(Modifier.fillMaxWidth()) {
            Function.entries.forEach { f ->
                val a = about(f)
                val on = f in state.on
                Row(
                    Modifier.fillMaxWidth().toggleable(on, enabled = state.hasKey, role = Role.Switch) { if (it) asking = f else store.turn(f, false) }
                        .heightIn(min = 56.dp).padding(vertical = if (state.compact) 4.dp else 10.dp),
                    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
                ) {
                    Icon(a.icon, null)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(a.name), style = MaterialTheme.typography.titleMedium)
                        if (!state.compact) Quiet(stringResource(a.does))
                    }
                    Switch(on, null, enabled = state.hasKey)
                }
            }
        }
        if (state.on.isNotEmpty()) TextButton(onClick = store::allOff) { Text(stringResource(R.string.all_off)) }
        Heading(R.string.spending)
        val used by animateFloatAsState((state.spent / state.cap.toFloat()).coerceIn(0f, 1f), tween(500), label = "spent")
        Text(stringResource(R.string.spent, dollars(state.spent), dollars(state.cap)))
        LinearProgressIndicator({ used }, Modifier.fillMaxWidth(), trackColor = MaterialTheme.colorScheme.outlineVariant)
        if (state.batchCount > 0) Quiet(pluralStringResource(R.plurals.waiting, state.batchCount, state.batchCount, dollars(state.batchCost)))
        Text(stringResource(R.string.cap), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(250_000L, 500_000L, 1_000_000L, 2_000_000L, 5_000_000L, 10_000_000L).forEach { c -> FilterChip(state.cap == c, { store.setCap(c) }, { Text(dollars(c)) }) }
        }
        Quiet(stringResource(R.string.cap_body))
    }
    asking?.let { f -> Consent(f, onYes = { store.turn(f, true); asking = null }, onNo = { asking = null }) }
}

/** Before turning something on: exactly what leaves the phone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Consent(f: Function, onYes: () -> Unit, onNo: () -> Unit) = ModalBottomSheet(onNo, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    val a = about(f)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
        Text(stringResource(a.name), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(stringResource(a.does))
        Text(stringResource(R.string.leaves), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(a.sends))
        Text(stringResource(R.string.stays), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.stays_body))
        Text(stringResource(R.string.filter_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(if (f == Function.Describe) R.string.filter_image else R.string.filter_body))
        Quiet(stringResource(R.string.others_text))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onNo, Modifier.weight(1f).heightIn(min = 56.dp), shape = MaterialTheme.shapes.small) { Text(stringResource(R.string.not_now)) }
            Solid(R.string.turn_on, Modifier.weight(1f), onClick = onYes)
        }
    }
}

@Composable
private fun KeyPage(store: Store, state: State, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Not saveable: the key must not end up in the saved state
    var key by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Problem?>(null) }
    Screen(stringResource(R.string.key), state.compact, bar = {
        BarIcon(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, back)
        if (state.hasKey) BarIcon(Icons.Outlined.Delete, R.string.key_delete) { store.deleteKey(); back() }
        Solid(R.string.key_save, Modifier.weight(1f), enabled = key.isNotBlank() && !checking) {
            checking = true
            problem = null
            scope.launch {
                val clean = key.trim()
                problem = withContext(Dispatchers.IO) {
                    try {
                        Claude(clean, store.testServer).use { it.check() }
                        store.saveKey(clean)
                        null
                    } catch (e: Trouble) {
                        e.problem
                    } catch (_: Exception) {
                        Problem.Failed
                    }
                }
                checking = false
                if (problem == null) { key = ""; back() }
            }
        }
    }) {
        Text(stringResource(R.string.key_how))
        TextButton(onClick = { open(context, "https://platform.claude.com/keys/api-keys") }) { Text(stringResource(R.string.key_open)) }
        Quiet(stringResource(R.string.key_where))
        if (state.hasKey) Text(stringResource(R.string.key_saved))
        // Over the field: under it, the keyboard would hide it
        problem?.let { Text(stringResource(problemText(it)), color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        OutlinedTextField(
            key, { key = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(stringResource(if (state.hasKey) R.string.key_new else R.string.key)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            trailingIcon = if (checking) { { CircularProgressIndicator(Modifier.size(24.dp)) } } else null,
            isError = problem != null,
        )
    }
}

private fun problemText(p: Problem) = when (p) {
    Problem.BadKey -> R.string.p_bad_key
    Problem.Offline -> R.string.p_offline
    Problem.Busy -> R.string.p_busy
    Problem.Credit -> R.string.p_credit
    Problem.Cap -> R.string.p_cap
    Problem.Refused -> R.string.p_refused
    else -> R.string.p_failed
}

/** The last requests, word for word. */
@Composable
private fun LogPage(store: Store, state: State, back: () -> Unit) {
    var cleared by remember { mutableStateOf(false) }
    val entries by produceState<List<LogEntry>?>(null, cleared) { value = withContext(Dispatchers.IO) { store.entries() } }
    var open by remember { mutableStateOf<Long?>(null) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            Modifier.weight(1f).statusBarsPadding().widthIn(max = 640.dp).fillMaxWidth(), contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(if (state.compact) 4.dp else 10.dp, Alignment.Bottom), reverseLayout = false,
        ) {
            item {
                Text(stringResource(R.string.log), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                Quiet(stringResource(if (entries?.isEmpty() == true) R.string.log_empty else R.string.log_body))
            }
            items(entries.orEmpty(), key = { "${it.at}-${it.sent.hashCode()}" }) { e ->
                val f = Function.entries.firstOrNull { it.name == e.function } ?: Function.Titles
                Column(Modifier.fillMaxWidth().clickable { open = if (open == e.at) null else e.at }.animateContentSize()) {
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Icon(about(f).icon, null)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(about(f).name) + if (e.count > 1) " × ${e.count}" else "", style = MaterialTheme.typography.titleMedium)
                            Quiet(DateUtils.getRelativeTimeSpanString(e.at).toString() + (e.problem?.let { p -> " · " + stringResource(problemText(Problem.entries.firstOrNull { it.name == p } ?: Problem.Failed)) } ?: ""))
                        }
                        Text(dollars(e.cost), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (open == e.at) {
                        if (e.images > 0) Quiet(stringResource(R.string.log_image))
                        SelectionContainer { Text(e.sent.take(20_000), style = MaterialTheme.typography.bodyMedium, overflow = TextOverflow.Clip, modifier = Modifier.padding(bottom = 12.dp)) }
                    }
                }
            }
        }
        Bar {
            BarIcon(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, back)
            Solid(R.string.log_clear, Modifier.weight(1f), enabled = !entries.isNullOrEmpty()) { store.clearLog(); cleared = !cleared }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Look(store: Store, state: State, licenses: () -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    Screen(stringResource(R.string.look), state.compact, bar = {
        BarIcon(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, back)
        Box(Modifier.weight(1f))
    }) {
        Heading(R.string.theme)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ThemeMode.System to R.string.theme_system, ThemeMode.Light to R.string.theme_light, ThemeMode.Dark to R.string.theme_dark)
                .forEach { (t, name) -> FilterChip(state.theme == t, { store.setTheme(t) }, { Text(stringResource(name)) }) }
        }
        Heading(R.string.color)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BoxColor.entries.forEach { c -> FilterChip(state.color == c, { store.setColor(c) }, { Text(stringResource(c.label)) }) }
        }
        Heading(R.string.density)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!state.compact, { store.setCompact(false) }, { Text(stringResource(R.string.density_roomy)) })
            FilterChip(state.compact, { store.setCompact(true) }, { Text(stringResource(R.string.density_compact)) })
        }
        Heading(R.string.about)
        Quiet(stringResource(R.string.about_body, BuildConfig.VERSION_NAME))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton({ open(context, "https://github.com/KbzonZito/shoebox_ai") }) { Text(stringResource(R.string.about_code)) }
            TextButton({ open(context, "https://github.com/KbzonZito/shoebox_ai/blob/main/PRIVACY.md") }) { Text(stringResource(R.string.about_privacy)) }
            TextButton(licenses) { Text(stringResource(R.string.about_licenses)) }
        }
    }
}

/** What the app is made of, with the whole text of each license. */
@Composable
private fun Licenses(state: State, back: () -> Unit) {
    val resources = LocalResources.current
    val texts by produceState(emptyList<String>()) {
        value = withContext(Dispatchers.IO) {
            listOf(R.raw.license_apache2, R.raw.license_ofl).flatMap { id -> resources.openRawResource(id).use { it.readBytes().decodeToString() }.split(Regex("\\n\\s*\\n")) }
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(Modifier.weight(1f).statusBarsPadding().widthIn(max = 640.dp).fillMaxWidth(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(if (state.compact) 8.dp else 12.dp)) {
            item { Text(stringResource(R.string.about_licenses), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() }) }
            item { Text(stringResource(R.string.licenses_body)) }
            items(texts) { Quiet(it.trim('\n')) }
        }
        Bar {
            BarIcon(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, back)
            Box(Modifier.weight(1f))
        }
    }
}
