package app.untitlednotes.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import app.untitlednotes.widget.UntitledWidgetReceiver
import androidx.annotation.StringRes
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.ui.theme.Accent
import kotlinx.coroutines.delay
import app.untitlednotes.data.moduleOn
import androidx.compose.runtime.key
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import app.untitlednotes.ui.components.pressScale
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpF
import app.untitlednotes.ui.components.BlastHost
import app.untitlednotes.ui.components.LocalBlast
import app.untitlednotes.ui.components.LocalPeek
import app.untitlednotes.ui.components.PeekHost
import app.untitlednotes.ui.components.StatusBarScrim
import app.untitlednotes.ui.components.LocalPageVisible
import app.untitlednotes.ui.components.followBounce
import app.untitlednotes.ui.settings.SettingsJump
import app.untitlednotes.ui.components.rememberEdgeBounce
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Settings
import app.untitlednotes.ui.components.rememberBlastState
import app.untitlednotes.ui.components.rememberPeekState
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.snapshotFlow
import kotlin.math.abs
import kotlin.math.absoluteValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.lerp
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.ui.components.BottomChrome
import app.untitlednotes.ui.components.LocalAppSettings
import app.untitlednotes.ui.components.LocalBottomChrome
import app.untitlednotes.ui.components.LocalScreenScope
import app.untitlednotes.ui.components.LocalSharedScope
import app.untitlednotes.ui.components.popOn
import app.untitlednotes.ui.components.eagerPagerFling
import app.untitlednotes.ui.components.rememberHaptics
import app.untitlednotes.ui.groceries.GroceriesScreen
import app.untitlednotes.ui.groceries.StoreEditorScreen
import app.untitlednotes.ui.groceries.StoresScreen
import app.untitlednotes.ui.notes.NoteEditorScreen
import app.untitlednotes.ui.notes.NotesScreen
import app.untitlednotes.ui.settings.SettingsScreen
import app.untitlednotes.ui.settings.LicensesScreen
import app.untitlednotes.ui.settings.TrashScreen
import app.untitlednotes.ui.tasks.TasksScreen
import app.untitlednotes.ui.theme.LocalIsDark
import androidx.compose.ui.platform.LocalContext
import app.untitlednotes.app
import app.untitlednotes.system.Sounds

sealed class Screen(val depth: Int) {
    data object Home : Screen(0)
    data class Editor(val noteId: Long, val sharedKey: String) : Screen(1)
    data object Settings : Screen(1)
    data object Stores : Screen(2)
    data object Licenses : Screen(2)
    data object Trash : Screen(2)
    data object Egg : Screen(2)
    data class StoreEditor(val storeId: Long) : Screen(3)
}

/**
 * Minimal navigator: a back stack of [Screen]s. It is saved with the activity
 * state, so back keeps going to the right place after Android recreates the
 * screen (theme change, app restored from the background).
 */
class Navigator(initial: List<Screen> = listOf(Screen.Home)) {
    val stack = mutableStateListOf<Screen>().apply { addAll(initial.ifEmpty { listOf(Screen.Home) }) }
    val current: Screen get() = stack.last()
    fun go(screen: Screen) {
        // Never stack the same screen twice (double tap on a button).
        if (stack.last() != screen) stack.add(screen)
    }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

    companion object {
        private fun encode(s: Screen) = when (s) {
            Screen.Home -> "home"
            Screen.Settings -> "settings"
            Screen.Stores -> "stores"
            Screen.Licenses -> "licenses"
            Screen.Trash -> "trash"
            Screen.Egg -> "egg"
            is Screen.Editor -> "editor|${s.noteId}|${s.sharedKey}"
            is Screen.StoreEditor -> "store|${s.storeId}"
        }

        private fun decode(v: String): Screen? = v.split('|').let { p ->
            when (p[0]) {
                "home" -> Screen.Home
                "settings" -> Screen.Settings
                "stores" -> Screen.Stores
                "licenses" -> Screen.Licenses
                "trash" -> Screen.Trash
                "egg" -> Screen.Egg
                "editor" -> p.getOrNull(1)?.toLongOrNull()?.let { Screen.Editor(it, p.getOrElse(2) { "note-$it" }) }
                "store" -> p.getOrNull(1)?.toLongOrNull()?.let { Screen.StoreEditor(it) }
                else -> null
            }
        }

        val Saver = listSaver<Navigator, String>(
            save = { nav -> nav.stack.map(::encode) },
            restore = { saved -> Navigator(saved.mapNotNull(::decode)) },
        )
    }
}

private enum class Tab(@StringRes val label: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    Notes(R.string.tab_notes, Icons.Outlined.EditNote, Icons.Rounded.EditNote),
    Tasks(R.string.tab_tasks, Icons.Outlined.TaskAlt, Icons.Rounded.TaskAlt),
    Groceries(R.string.tab_groceries, Icons.Outlined.ShoppingCart, Icons.Rounded.ShoppingCart),
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun App(
    vm: AppViewModel,
    requestedTab: Int? = null,
    onTabHandled: () -> Unit = {},
    showWhatsNew: Boolean = false,
    requestedNote: Long? = null,
    onNoteHandled: () -> Unit = {},
    requestedStore: Long? = null,
    onStoreHandled: () -> Unit = {},
    onWhatsNewShown: () -> Unit = {},
) {
    val nav = rememberSaveable(saver = Navigator.Saver) { Navigator() }
    var tab by rememberSaveable { mutableIntStateOf(vm.settings.startTab) }
    val saveable = rememberSaveableStateHolder()
    val peek = rememberPeekState()
    // "What's new": the activity decides when an opening shows it (see MainActivity.onStart);
    // it can also be opened from About. Saved only so an open sheet survives a rotation.
    val host = LocalActivity.current
    val version = LocalContext.current.app.versionName
    var whatsNew by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(showWhatsNew) {
        if (showWhatsNew) {
            whatsNew = true
            onWhatsNewShown()
        }
    }
    // A notification asked for a tab: go back to the home screen and show it.
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            while (nav.stack.size > 1) nav.back()
            tab = requestedTab
            onTabHandled()
        }
    }
    // The notes widget asked for a note: open it in the editor (from the home screen).
    LaunchedEffect(requestedNote) {
        val id = requestedNote ?: return@LaunchedEffect
        if (vm.note(id) != null) {
            while (nav.stack.size > 1) nav.back()
            tab = TAB_NOTES // going back from the note lands on Notes, not the last tab
            nav.go(Screen.Editor(id, "note-$id"))
        }
        onNoteHandled()
    }
    // The groceries widget asked for a store: Groceries tab, on that store.
    var storeToOpen by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(requestedStore) {
        val id = requestedStore ?: return@LaunchedEffect
        while (nav.stack.size > 1) nav.back()
        tab = TAB_GROCERIES
        storeToOpen = id
        onStoreHandled()
    }
    val blast = rememberBlastState()

    // Keep status/navigation bar icons readable when the theme is forced light/dark.
    val dark = LocalIsDark.current
    LaunchedEffect(dark) {
        val style = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark }
        (host as? ComponentActivity)?.enableEdgeToEdge(style, style)
    }

    CompositionLocalProvider(LocalAppSettings provides vm.settings, LocalPeek provides peek, LocalBlast provides blast) {
        // Surface sets the content color, so text is never black-on-black in dark mode.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            if (!vm.settings.onboarded) Onboarding(vm) else Box(Modifier.fillMaxSize()) {
                SharedTransitionLayout(
                    Modifier.graphicsLayer {
                        // The page behind a peek softly blurs.
                        val p = peek.progress.value.coerceIn(0f, 1f)
                        renderEffect = if (p > 0.01f) BlurEffect(18.dp.toPx() * p, 18.dp.toPx() * p, TileMode.Decal) else null
                    },
                ) {
                    CompositionLocalProvider(LocalSharedScope provides this) {
                        AnimatedContent(
                            targetState = nav.current,
                            transitionSpec = {
                                if (initialState is Screen.Editor || targetState is Screen.Editor) {
                                    // Container transform handles the motion; just crossfade the rest.
                                    fadeIn(tween(250)) togetherWith fadeOut(tween(200))
                                } else {
                                    // Material "shared axis X" for hierarchical navigation.
                                    val forward = targetState.depth > initialState.depth
                                    val dir = if (forward) 1 else -1
                                    (slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 380f)) { it * dir / 4 } + fadeIn(tween(220, 60)))
                                        .togetherWith(slideOutHorizontally(spring(dampingRatio = 0.9f, stiffness = 380f)) { -it * dir / 4 } + fadeOut(tween(120)))
                                        .apply { targetContentZIndex = targetState.depth.toFloat() }
                                }
                            },
                            label = "screen",
                        ) { target ->
                            CompositionLocalProvider(LocalScreenScope provides this) {
                                when (target) {
                                    Screen.Home -> saveable.SaveableStateProvider("home") {
                                        Home(vm = vm, tab = tab, onTab = { tab = it }, nav = nav, openStore = storeToOpen, onStoreOpened = { storeToOpen = null }, canInvite = !whatsNew)
                                    }
                                    is Screen.Editor -> NoteEditorScreen(
                                        vm = vm,
                                        noteId = target.noteId,
                                        sharedKey = target.sharedKey,
                                        onBack = {
                                            if (vm.note(target.noteId)?.isBlank == true) vm.deleteNote(target.noteId, toTrash = false)
                                            nav.back()
                                        },
                                    )
                                    Screen.Settings -> SettingsScreen(vm, onBack = nav::back, onStores = { nav.go(Screen.Stores) }, onLicenses = { nav.go(Screen.Licenses) }, onTrash = { nav.go(Screen.Trash) }, onWhatsNew = { whatsNew = true }, onEgg = { nav.go(Screen.Egg) })
                                    Screen.Trash -> TrashScreen(vm, onBack = nav::back)
                                    Screen.Egg -> EggScreen(version, onBack = nav::back)
                                    Screen.Licenses -> LicensesScreen(onBack = nav::back)
                                    Screen.Stores -> StoresScreen(vm, onBack = nav::back, onOpen = { nav.go(Screen.StoreEditor(it)) })
                                    is Screen.StoreEditor -> StoreEditorScreen(vm, target.storeId, onBack = nav::back)
                                }
                            }
                        }
                    }
                }
                PeekHost(peek)
                BlastHost(blast)
                if (whatsNew) {
                    val seen = { vm.updateSettings { it.copy(lastSeenVersion = version) } }
                    WhatsNewSheet(
                        version = version,
                        onDismiss = { whatsNew = false; seen() },
                        onNeverShow = if (vm.settings.whatsNew == WhatsNewMode.Never) null else {
                            { whatsNew = false; vm.updateSettings { it.copy(whatsNew = WhatsNewMode.Never, lastSeenVersion = version) } }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Home(
    vm: AppViewModel,
    tab: Int,
    onTab: (Int) -> Unit,
    nav: Navigator,
    openStore: Long? = null,
    onStoreOpened: () -> Unit = {},
    canInvite: Boolean = true,
) {
    val haptic = rememberHaptics()
    val scope = rememberCoroutineScope()
    val settings = vm.settings
    // Modules turned on, in tab order. [tab] is a module (0 Notes, 1 Tasks, 2 Groceries),
    // the pager only has the pages of the modules turned on.
    val tabs = remember(settings.notesOn, settings.tasksOn, settings.groceriesOn) {
        Tab.entries.filter { settings.moduleOn(it.ordinal) }
    }
    fun pageOf(module: Int) = tabs.indexOfFirst { it.ordinal == module }.coerceAtLeast(0)
    val pager = key(tabs) { rememberPagerState(initialPage = pageOf(tab)) { tabs.size } }
    val start = pageOf(settings.startTab)
    val hideOnScroll = vm.settings.hideNavOnScroll
    var navVisible by remember { mutableStateOf(true) }
    val navProgress by animateFloatAsState(
        if (navVisible) 1f else 0f,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "nav",
    )
    var navHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val navHeight = with(density) { navHeightPx.toDp() }
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Scrolling down hides the bar (more room for content), scrolling up brings it back.
    val scrollWatcher = remember(hideOnScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (hideOnScroll && abs(available.y) > abs(available.x)) {
                    if (available.y < -6f) navVisible = false else if (available.y > 6f) navVisible = true
                }
                return Offset.Zero
            }
        }
    }
    val selected = pager.targetPage
    // Pulling right on Notes (nothing before it) bounces back.
    val edge = rememberEdgeBounce(canPullRight = { pager.currentPage == 0 })
    // A tab asked from outside (widget, notification) jumps there directly. The page the
    // user lands on is reported back, but not the initial one: on a cold start it would
    // overwrite the tab the widget asked for.
    LaunchedEffect(tab, pager) { pageOf(tab).let { if (pager.settledPage != it) pager.scrollToPage(it) } }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { tabs.getOrNull(it)?.let { t -> onTab(t.ordinal) } } }
    LaunchedEffect(selected, hideOnScroll) { navVisible = true }
    BackHandler(enabled = pager.currentPage != start) { scope.launch { pager.animateScrollToPage(start) } }

    val chrome = BottomChrome(navHeight) { lerp(systemBottom, navHeight, navProgress) }

    CompositionLocalProvider(LocalBottomChrome provides chrome) {
        Box(Modifier.fillMaxSize()) {
            // Swipe between Notes, Tasks and Groceries.
            HorizontalPager(
                state = pager,
                flingBehavior = eagerPagerFling(pager),
                beyondViewportPageCount = 2,
                modifier = Modifier.fillMaxSize().nestedScroll(scrollWatcher).nestedScroll(edge).followBounce(edge),
                key = { tabs[it].name },
            ) { page ->
                Box(Modifier.fillMaxSize()) {
                    // Each tab plays its entrance when it is the page being shown (or swiped to).
                    CompositionLocalProvider(LocalPageVisible provides (pager.targetPage == page)) {
                        when (tabs[page]) {
                            Tab.Notes -> {
                                val newNote = {
                                    nav.go(Screen.Editor(vm.newNote(), "note-fab"))
                                }
                                // "+" on a Note widget: a new note.
                                val shown = pager.settledPage == page
                                LaunchedEffect(AddRequest.tab, shown) {
                                    if (AddRequest.tab == 0 && shown) { delay(150); AddRequest.tab = null; newNote() }
                                }
                                NotesScreen(vm, onOpen = { nav.go(Screen.Editor(it, "note-$it")) }, onNew = newNote)
                            }
                            Tab.Tasks -> TasksScreen(vm, onTaskSettings = { SettingsJump.tasks = true; nav.go(Screen.Settings) })
                            Tab.Groceries -> GroceriesScreen(
                                vm,
                                active = pager.settledPage == page,
                                openStore = openStore,
                                onStoreOpened = onStoreOpened,
                                onStores = { nav.go(Screen.Stores) },
                            )
                        }
                    }
                }
            }

            StatusBarScrim(Modifier.align(Alignment.TopCenter))

            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { navHeightPx = it.height }
                    .graphicsLayer { translationY = (1f - navProgress) * size.height },
            ) {
                BottomBar(pager, tabs, selected, onSettings = { nav.go(Screen.Settings) }) { i ->
                    if (i != selected) haptic(HapticFeedbackType.SegmentTick)
                    scope.launch { pager.animateScrollToPage(i) }
                }
            }

            // The guided tour: offered once. Each step brings its tab.
            val context = LocalContext.current
            val widgets = remember { AppWidgetManager.getInstance(context) }
            val tourSteps = remember(tabs) { tourSteps(tabs.map { it.ordinal }, Tour.tab(SETTINGS_TAB), widgets.isRequestPinAppWidgetSupported) }
            val seenTour = { vm.updateSettings { it.copy(seenHints = it.seenHints + Tour.SEEN) } }
            // Where the tour is goes in the settings: closed halfway, the app picks it up there.
            // Once it's over, the sample task it made goes away.
            LaunchedEffect(Unit) {
                if (Tour.step == null) vm.settings.tourStep?.let { Tour.step = it }
                snapshotFlow { Tour.step }.collect { now ->
                    val demo = vm.settings.tourDemo
                    if (now == null && demo != null) vm.tasks.removeAll { it.id == demo }
                    if (vm.settings.tourStep != now || (now == null && demo != null)) {
                        vm.updateSettings { it.copy(tourStep = now, tourDemo = if (now == null) null else it.tourDemo) }
                    }
                }
            }
            val step = Tour.step
            // Not over "What's new": one thing at a time.
            if (step == null && canInvite && Tour.SEEN !in settings.seenHints) {
                TourInvite(onStart = { seenTour(); Tour.step = 0 }, onDecline = seenTour)
            }
            // Then, and never during the tour or over "What's new": staying up to date.
            if (step == null && canInvite && Tour.SEEN in settings.seenHints) UpdatePrompts(vm)
            // A tour picked up after a restart waits for "What's new" to be closed.
            if (step != null && canInvite) {
                if (step !in tourSteps.indices) {
                    LaunchedEffect(Unit) { Tour.step = null }
                } else {
                    val current = tourSteps[step]
                    val page = current.module?.let(::pageOf)
                    // The step's tab, and back to it if something else moved the pager (a widget
                    // opening Groceries while the tour runs). The card fades out first, then the
                    // page slides over, slower than a tap on a tab, so the eye can follow.
                    LaunchedEffect(step, pager.settledPage) {
                        navVisible = true
                        if (page != null && pager.settledPage != page) {
                            delay(TOUR_PAGE_DELAY_MS)
                            pager.animateScrollToPage(page, animationSpec = TourPageSpec)
                        }
                    }
                    val moving = page != null && (pager.settledPage != page || pager.isScrollInProgress)

                    // The swipe to try: on a sample task of its own, never on one of yours. Once
                    // it's checked off, the tour goes on by itself.
                    val trying = current.extra == TourExtra.Swipe
                    val sample = stringResource(R.string.tour_swipe_demo)
                    LaunchedEffect(trying) {
                        if (!trying || vm.tasks.any { it.id == vm.settings.tourDemo }) return@LaunchedEffect
                        vm.addTask(sample, "", Accent.None, null)
                        val id = vm.tasks.last().id
                        vm.updateSettings { it.copy(tourDemo = id) }
                    }
                    val sampleDone = vm.tasks.firstOrNull { it.id == settings.tourDemo }?.done == true
                    LaunchedEffect(trying, sampleDone) {
                        if (trying && sampleDone) {
                            delay(900)
                            if (Tour.step == step) Tour.step = step + 1
                        }
                    }

                    // Checked off: the row leaves the list. The hole and card step aside until
                    // the next step, instead of chasing it.
                    TourOverlay(
                        tourSteps, step, moving || (trying && sampleDone),
                        onNext = { Tour.step = step + 1 },
                        onEnd = { Tour.step = null; seenTour() },
                        onAction = {
                            // The launcher asks where to put it; the tour goes on meanwhile.
                            widgets.requestPinAppWidget(ComponentName(context, UntitledWidgetReceiver::class.java), null, null)
                            Tour.step = step + 1
                        },
                    )
                }
            }
        }
    }
}

/**
 * Bottom navigation with Material 3 Expressive character: the selection pill
 * follows the pager continuously (it tracks the finger during a swipe) and
 * stretches like a drop halfway between tabs; the newly selected icon pops.
 */
@Composable
private fun BottomBar(pager: PagerState, tabs: List<Tab>, selected: Int, onSettings: () -> Unit, onSelect: (Int) -> Unit) {
    val pill = MaterialTheme.colorScheme.secondaryContainer
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.tourTarget(Tour.NAV)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(80.dp),
        ) {
            // The modules turned on, then Settings (a shortcut, not a page: the pill never goes there).
            val itemWidth = maxWidth / (tabs.size + 1)
            // Drawn in the draw phase only: following the swipe costs no recomposition.
            Box(
                Modifier.matchParentSize().drawBehind {
                    val position = pager.currentPage + pager.currentPageOffsetFraction
                    val stretch = sin(PI * (position - floor(position))).toFloat()
                    val width = 64.dp.toPx() * (1f + 0.5f * stretch)
                    val height = 32.dp.toPx() * (1f - 0.12f * stretch)
                    val centerX = (position + 0.5f) * itemWidth.toPx()
                    val top = 12.dp.toPx() + (32.dp.toPx() - height) / 2f
                    drawRoundRect(pill, Offset(centerX - width / 2f, top), Size(width, height), CornerRadius(height / 2f))
                },
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { i, t -> BottomBarItem(stringResource(t.label), t.icon, t.selectedIcon, i == selected, Modifier.weight(1f).tourTarget(Tour.tab(t.name))) { onSelect(i) } }
                BottomBarItem(stringResource(R.string.tab_settings), Icons.Outlined.Settings, Icons.Rounded.Settings, selected = false, Modifier.weight(1f).tourTarget(Tour.tab(SETTINGS_TAB)), onClick = onSettings)
            }
        }
    }
}

@Composable
private fun BottomBarItem(label: String, icon: ImageVector, selectedIcon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val labelColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "label",
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxHeight()
            .selectable(selected, interaction, indication = null, role = Role.Tab, onClick = onClick)
            .pressScale(interaction, 0.9f)
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp, 32.dp), contentAlignment = Alignment.Center) {
            Icon(
                if (selected) selectedIcon else icon, null,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.popOn(selected),
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private const val TAB_NOTES = 0
private const val SETTINGS_TAB = "Settings"
private const val TAB_GROCERIES = 2
