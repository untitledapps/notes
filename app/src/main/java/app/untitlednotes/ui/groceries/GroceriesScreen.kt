package app.untitlednotes.ui.groceries

import app.untitlednotes.ui.components.jsonSaver
import app.untitlednotes.ui.components.ReopenPeek
import io.github.untitledapps.kit.components.SheetHead
import io.github.untitledapps.kit.sound.KitSound
import io.github.untitledapps.kit.components.LocalPageOnTop
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.ui.graphics.TransformOrigin
import androidx.activity.compose.PredictiveBackHandler
import io.github.untitledapps.kit.components.followBounce


import androidx.compose.ui.semantics.selected


import androidx.compose.foundation.layout.BoxWithConstraints

import app.untitlednotes.data.PlaceTrigger
import androidx.compose.material.icons.outlined.WrongLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.untitlednotes.ui.components.PanelColumn
import io.github.untitledapps.kit.components.AccentPicker
import io.github.untitledapps.kit.theme.Accent
import app.untitlednotes.ui.components.FirstHint
import app.untitlednotes.ui.components.Hints
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.text.style.TextOverflow
import app.untitlednotes.data.Quantity
import app.untitlednotes.markdown.Links
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.widthIn
import app.untitlednotes.R
import androidx.compose.runtime.snapshotFlow
import app.untitlednotes.ui.components.LocalBlast
import io.github.untitledapps.kit.components.ConfirmDeleteButton
import app.untitlednotes.ui.components.AddFab
import app.untitlednotes.ui.components.addFabColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.data.GroceryItem
import app.untitlednotes.data.Store
import app.untitlednotes.system.Sounds
import io.github.untitledapps.kit.components.EmptyState
import app.untitlednotes.ui.components.LocalBottomChrome
import io.github.untitledapps.kit.components.SectionHeader
import io.github.untitledapps.kit.components.StrikeText
import io.github.untitledapps.kit.components.ProgressPill
import io.github.untitledapps.kit.components.enterStagger
import app.untitlednotes.ui.components.fabLift
import io.github.untitledapps.kit.components.rememberEntrance
import io.github.untitledapps.kit.components.rememberHaptics
import io.github.untitledapps.kit.components.segmentShape
import io.github.untitledapps.kit.theme.colors
import app.untitlednotes.ui.components.BigTitle
import io.github.untitledapps.kit.components.EdgeBounce
import io.github.untitledapps.kit.components.eagerPagerFling
import app.untitlednotes.ui.components.LocalPeek
import app.untitlednotes.ui.components.peekSource
import app.untitlednotes.ui.components.rememberPeekOpener
import app.untitlednotes.ui.components.statusBarTop
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.platform.LocalContext
import app.untitlednotes.data.GroceryShare
import app.untitlednotes.system.ShareOut
import androidx.compose.material.icons.rounded.Close
import io.github.untitledapps.kit.components.IconSwap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.untitlednotes.data.matches
import app.untitlednotes.ui.AddRequest

@Composable
fun GroceriesScreen(
    vm: AppViewModel,
    active: Boolean,
    onStores: () -> Unit,
    /** A store to show (asked by the widget), then [onStoreOpened]. */
    openStore: Long? = null,
    onStoreOpened: () -> Unit = {},
) {
    val stores = vm.stores
    val pager = rememberPagerState { stores.size }
    var searching by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // A store just made: shown as soon as it's in the pager.
    var goTo by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(goTo, stores.size) {
        val i = stores.indexOfFirst { it.id == goTo }
        if (i >= 0) {
            pager.animateScrollToPage(i)
            goTo = null
        }
    }
    val newStore = stringResource(R.string.new_store)
    LaunchedEffect(openStore, stores.size) {
        val i = stores.indexOfFirst { it.id == openStore }
        if (i >= 0) {
            pager.scrollToPage(i)
            onStoreOpened()
        }
    }
    // Pulling past the last store bounces (past the first one swipes to Tasks).
    val edgeBounce = remember(pager) { EdgeBounce(scope, canPullLeft = { pager.currentPage == pager.pageCount - 1 }) }
    val keepAwake = active && vm.settings.keepScreenOnInGroceries
    // The + button grows into the add form (container transform).
    val peek = LocalPeek.current
    val openPeek = rememberPeekOpener()
    val fabColor = addFabColor
    val haptic = rememberHaptics()
    val rowColor = MaterialTheme.colorScheme.surfaceContainer
    val showStore = { id: Long -> goTo = id }
    val closeForm: () -> Unit = { peek?.close() }
    fun storeShown() = stores.getOrNull(pager.currentPage.coerceAtMost(stores.lastIndex))
    ReopenPeek({ it == FAB_KEY || it == NEW_STORE_KEY || it.startsWith("grocery-") }) { state, key ->
        when (key) {
            FAB_KEY -> state.open(key, fabColor, 16.dp, groceryForm(vm, storeShown()?.id, showStore, closeForm))
            NEW_STORE_KEY -> state.open(key, fabColor, 24.dp, groceryForm(vm, null, showStore, closeForm))
            else -> key.removePrefix("grocery-").toLongOrNull()?.let(vm::grocery)?.let { state.open(key, rowColor, 20.dp, groceryCard(vm, it.id)) }
        }
    }

    // In-store mode (setting): keep the screen on while this tab is visible.
    val view = LocalView.current
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(pager.currentPage) { if (active) haptic(HapticFeedbackType.SegmentTick) }

    // The last item of the store shown goes in the cart: "ka-ching" (its pill celebrates).
    // Only a real finish counts (one more item in the cart), not a store switch or a deletion.
    // Only on screen: from the widget (app in the background), the widget plays it.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(pager, stores.size) {
        var before: Triple<Long, Int, Int>? = null
        snapshotFlow {
            stores.getOrNull(pager.currentPage)?.let { st ->
                val items = vm.groceriesOf(st.id)
                Triple(st.id, items.count { !it.checked }, items.count { it.checked })
            }
        }.collect { now ->
            val was = before
            before = now
            if (now != null && was != null && now.first == was.first && was.second > 0 && now.second == 0 && now.third > was.third &&
                lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            ) {
                haptic(HapticFeedbackType.Confirm)
                Sounds.play(KitSound.Checkout)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().nestedScroll(edgeBounce)) {
            val left = vm.groceries.count { !it.checked }
            val total = vm.groceries.size
            BigTitle(
                stringResource(R.string.tab_groceries),
                Modifier.padding(top = statusBarTop()).padding(horizontal = 16.dp),
                subtitle = if (total == 0) stringResource(R.string.no_items) else if (left == 0) stringResource(R.string.nothing_to_buy) else pluralStringResource(R.plurals.items_to_buy, left, left),
                progress = total.takeIf { it > 0 }?.let { (total - left).toFloat() / it },
            ) {
                if (stores.isNotEmpty()) IconButton(onClick = { searching = !searching }) {
                    IconSwap(searching) { if (it) Icon(Icons.Rounded.Close, stringResource(R.string.close_search)) else Icon(Icons.Rounded.Search, stringResource(R.string.search_every_store)) }
                }
                // Shares the store on screen, what's left to buy; greyed out when there is nothing.
                val shown = stores.getOrNull(pager.currentPage)
                val otherAisle = stringResource(R.string.other_aisle)
                val shareText = shown?.let { GroceryShare.text(it, vm.groceries, otherAisle) }
                if (shown != null && !searching) {
                    val context = LocalContext.current
                    IconButton(enabled = shareText != null, onClick = { shareText?.let { ShareOut.text(context, shown.name, it) } }) {
                        Icon(Icons.Rounded.Share, stringResource(R.string.share_list, shown.name))
                    }
                }
                IconButton(onClick = onStores) { Icon(Icons.Outlined.Storefront, stringResource(R.string.manage_stores)) }
            }
            // The last store deleted while searching: back to the empty state and its + button.
            LaunchedEffect(stores.isEmpty()) { if (stores.isEmpty()) searching = false }
            if (searching && stores.isNotEmpty()) {
                GrocerySearch(vm, stores, active, onClose = { searching = false }) { i ->
                    searching = false
                    scope.launch { pager.scrollToPage(i) }
                }
                return@Column
            }
            if (stores.isEmpty()) {
                // Like the other tabs: the empty state, and the + button for the first store.
                EmptyState(Icons.Outlined.Storefront, stringResource(R.string.no_stores), body = stringResource(R.string.no_stores_body))
                return@Column
            }
            // Store tabs: rounded pills, the selected one filled with the store color.
            // The row glides to center the selected store, as far as its ends allow. (Not
            // bringIntoView: that request also bubbled up to the tab pager and jumped the whole
            // app to Groceries.)
            val tabs = rememberLazyListState()
            LaunchedEffect(pager.currentPage) {
                val page = pager.currentPage
                // Off screen: bring it in first, then center it.
                if (tabs.layoutInfo.visibleItemsInfo.none { it.index == page }) tabs.scrollToItem(page)
                val info = tabs.layoutInfo
                val item = info.visibleItemsInfo.firstOrNull { it.index == page } ?: return@LaunchedEffect
                val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
                tabs.animateScrollBy((item.offset + item.size / 2 - center).toFloat(), spring(dampingRatio = 0.9f, stiffness = 300f))
            }
            LazyRow(
                state = tabs,
                modifier = Modifier.fillMaxWidth().followBounce(edgeBounce, 0.6f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(stores, key = { _, s -> s.id }) { i, store ->
                    val items = vm.groceriesOf(store.id)
                    StoreTab(
                        store = store,
                        done = items.count { it.checked },
                        total = items.size,
                        selected = pager.currentPage == i,
                    ) { scope.launch { pager.animateScrollToPage(i) } }
                }
                item(key = "new-store") {
                    Surface(
                        onClick = { openPeek(NEW_STORE_KEY, fabColor, 24.dp, groceryForm(vm, null, showStore, closeForm)) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.peekSource(NEW_STORE_KEY).semantics { contentDescription = newStore },
                    ) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            HorizontalPager(
                state = pager,
                flingBehavior = eagerPagerFling(pager),
                modifier = Modifier.fillMaxSize().followBounce(edgeBounce),
                beyondViewportPageCount = 1,
                key = { stores[it].id },
            ) { page ->
                StoreList(vm, stores[page])
            }
        }

        // "+" on a Groceries widget: the add form of the store shown.
        // Once the Groceries page is the one shown (the app may still be switching to it).
        LaunchedEffect(AddRequest.tab, stores.size, active) {
            if (AddRequest.tab == 2 && stores.isNotEmpty() && active) {
                searching = false
                delay(250)
                openPeek(FAB_KEY, fabColor, 16.dp, groceryForm(vm, storeShown()?.id, showStore, closeForm))
                AddRequest.tab = null
            }
        }
        if (!searching) {
            // No store yet: the + makes the first one, then turns into the list's add form.
            AddFab(
                if (stores.isEmpty()) newStore else stringResource(R.string.add_item),
                open = peek?.key == FAB_KEY,
                onClick = { openPeek(FAB_KEY, fabColor, 16.dp, groceryForm(vm, storeShown()?.id, showStore, closeForm)) },
                modifier = Modifier.align(Alignment.BottomEnd).fabLift().padding(16.dp).peekSource(FAB_KEY),
            )
        }
    }

}

@Composable
private fun StoreList(vm: AppViewModel, store: Store, modifier: Modifier = Modifier) {
    val items = vm.groceriesOf(store.id)
    val toBuy = items.filterNot { it.checked }
    val inCart = items.filter { it.checked }.sortedByDescending { it.checkedAt }
    val otherAisle = stringResource(R.string.other_aisle)
    val entrance = rememberEntrance()

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = LocalBottomChrome.current.listPadding + 96.dp),
    ) {
        if (items.isEmpty()) {
            item(key = "empty") { EmptyState(Icons.Outlined.ShoppingCart, stringResource(R.string.list_empty)) }
        }
        var index = 0
        if (store.usesAisles) {
            val byAisle = toBuy.groupBy { it.aisleId }
            store.aisles.forEach { aisle ->
                byAisle[aisle.id]?.let { group(it, "a-${aisle.id}", aisle.name, aisle.accent, vm, store, index, entrance); index += it.size + 1 }
            }
            (toBuy.filter { item -> store.aisles.none { it.id == item.aisleId } }).takeIf { it.isNotEmpty() }
                ?.let { group(it, "a-none", otherAisle, Accent.None, vm, store, index, entrance) }
        } else if (toBuy.isNotEmpty()) {
            group(toBuy, "all", null, Accent.None, vm, store, 0, entrance)
        }
        if (inCart.isNotEmpty()) {
            item(key = "cart-h") {
                // Same Clear as completed tasks: the button arms, then the shredder takes the cart.
                val blast = LocalBlast.current
                val paper = store.accent.colors()
                SectionHeader(stringResource(R.string.in_cart_count, inCart.size), Modifier.animateItem()) {
                    ConfirmDeleteButton(
                        label = stringResource(R.string.clear),
                        armedLabel = stringResource(R.string.tap_again_to_clear),
                        requireConfirm = false,
                        onConfirm = {
                            val removed = vm.clearChecked(store.id)
                            blast?.show(
                                blast.resources.getQuantityString(R.plurals.items_cleared, removed.size, removed.size),
                                removed.joinToString(", ") { it.name },
                                onUndo = { vm.restoreGroceries(removed) },
                                paper = if (store.accent.isNone) null else paper.container,
                                ink = if (store.accent.isNone) null else paper.onContainer,
                            )
                        },
                    )
                }
            }
            itemsIndexed(inCart, key = { _, it -> it.id }, contentType = { _, _ -> "grocery" }) { i, item ->
                GroceryRow(item, i, inCart.size, vm, store, Modifier.animateItem())
            }
        }
    }
}

private fun LazyListScope.group(
    items: List<GroceryItem>, key: String, title: String?, accent: Accent,
    vm: AppViewModel, store: Store, startIndex: Int, entrance: Boolean,
) {
    if (title != null) {
        item(key = "h-$key") { AisleHeader(title, accent, items.size, Modifier.animateItem().enterStagger(startIndex, entrance)) }
    }
    itemsIndexed(items, key = { _, it -> it.id }, contentType = { _, _ -> "grocery" }) { i, item ->
        GroceryRow(item, i, items.size, vm, store, Modifier.animateItem().enterStagger(startIndex + i + 1, entrance))
    }
}

/** Small colored header between aisles: a dot, the aisle name and how many items are left in it. */
@Composable
private fun AisleHeader(title: String, accent: Accent, count: Int, modifier: Modifier = Modifier) {
    val c = accent.colors()
    val strong = if (accent.isNone) MaterialTheme.colorScheme.onSurfaceVariant else c.strong
    Row(modifier.fillMaxWidth().padding(start = 4.dp, top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = if (accent.isNone) MaterialTheme.colorScheme.surfaceContainerHigh else c.container) {
            Row(Modifier.padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(strong))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = if (accent.isNone) MaterialTheme.colorScheme.onSurface else c.onContainer)
                Spacer(Modifier.width(6.dp))
                Text("$count", style = MaterialTheme.typography.labelMedium, color = strong)
            }
        }
    }
}

@Composable
private fun GroceryRow(item: GroceryItem, index: Int, count: Int, vm: AppViewModel, store: Store, modifier: Modifier = Modifier) {
    val openPeek = rememberPeekOpener()
    val rowColor = MaterialTheme.colorScheme.surfaceContainer
    val haptic = rememberHaptics()
    var shownChecked by remember(item.id, item.checked) { mutableStateOf(item.checked) }
    var pending by remember(item.id, item.checked) { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (shownChecked) 0.7f else 1f, label = "alpha")
    val toggle = {
        if (!pending) {
            pending = true
            haptic(if (shownChecked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            Sounds.play(if (shownChecked) KitSound.ItemUncheck else KitSound.ItemCheck)
            shownChecked = !shownChecked
            // In the store's scope: the change still happens if the row leaves the screen meanwhile.
            val checked = shownChecked
            vm.scope.launch { delay(320); vm.setGroceryChecked(item.id, checked) }
        }
    }
    Surface(
        modifier = modifier.padding(bottom = 2.dp).peekSource("grocery-${item.id}").fillMaxWidth(),
        shape = segmentShape(index, count),
        color = rowColor,
    ) {
        Row(
            Modifier
                .combinedClickable(
                    // Tap the row for details (quantity, aisle…); the checkbox puts it in the cart.
                    onClick = { openPeek("grocery-${item.id}", rowColor, 20.dp, groceryCard(vm, item.id)) },
                    onLongClick = { openPeek("grocery-${item.id}", rowColor, 20.dp, groceryCard(vm, item.id)) },
                )
                .padding(start = 4.dp, end = 16.dp)
                .graphicsLayer { this.alpha = alpha },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = shownChecked, onCheckedChange = { toggle() }, Modifier.semantics { contentDescription = item.name })
            StrikeText(Links.linkify(item.name, MaterialTheme.colorScheme.primary), shownChecked, MaterialTheme.typography.bodyLarge, Modifier.weight(1f).padding(vertical = 14.dp))
            if (item.quantity.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                QuantityPill(item.quantity)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddItemPanel(vm: AppViewModel, store: Store, onClose: () -> Unit) {
    val haptic = rememberHaptics()
    var name by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("") }
    var aisleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var typing by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val accent = store.accent.colors()
    // "2 kg pommes": the quantity typed with the name shows in the stepper before adding.
    val typed = remember(name) { Quantity.parse(name) }
    val shownQty = quantity.ifBlank { typed.quantity }

    fun add() {
        if (name.isBlank()) return
        haptic(HapticFeedbackType.Confirm)
        vm.addGrocery(store.id, name, quantity, aisleId)
        // Stay open for fast multi-item entry.
        name = ""; quantity = ""; typing = false
        focus.requestFocus()
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        // The suggestions come and go as you type: the card grows and shrinks smoothly.
        PanelColumn(
            Modifier.fillMaxWidth().animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()).padding(24.dp),
            16.dp,
            content = {
            Text(stringResource(R.string.add_to_store, store.name), style = MaterialTheme.typography.titleLarge, color = accent.strong)
            // Name and quantity side by side; on a narrow card (small screen, large text) the
            // quantity goes under the name, which keeps the whole width.
            BoxWithConstraints {
            val narrow = maxWidth < 300.dp
            val field: @Composable (Modifier) -> Unit = { m ->
                FirstHint(vm, Hints.GROCERY_QUANTITY, stringResource(R.string.hint_grocery_quantity), m) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth().focusRequester(focus), placeholder = { Text(stringResource(R.string.item)) }, singleLine = true)
                }
            }
            val stepper: @Composable () -> Unit = {
                // Small stepper like the item card's; tap the number to type a unit ("500 g").
                AnimatedContent(typing, label = "qtyMode") { edit ->
                    if (edit) {
                        val qtyFocus = remember { FocusRequester() }
                        LaunchedEffect(Unit) { qtyFocus.requestFocus() }
                        OutlinedTextField(
                            shownQty, { quantity = it },
                            Modifier.width(120.dp).focusRequester(qtyFocus),
                            placeholder = { Text("500 g") }, singleLine = true,
                        )
                    } else {
                        QtyStepper(shownQty, { quantity = it }, accent.strong, onTapValue = { typing = true })
                    }
                }
            }
            if (narrow) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) { field(Modifier.fillMaxWidth()); stepper() }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { field(Modifier.weight(1f)); stepper() }
            }
            }
            // One line that scrolls sideways: a long name never squeezes the others (or the card).
            val suggestions = vm.suggestions(store.id, typed.name)
            if (suggestions.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { s ->
                        SuggestionChip(
                            onClick = { quantity = shownQty.ifBlank { s.quantity }; name = s.name; aisleId = s.aisleId },
                            label = { Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp)) },
                        )
                    }
                }
            }
            if (store.usesAisles) {
                Text(stringResource(R.string.aisle), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AisleChips(store, aisleId) { aisleId = it }
            }
        }, actions = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.done)) }
                Spacer(Modifier.width(8.dp))
                Button(onClick = ::add, enabled = name.isNotBlank()) { Text(stringResource(R.string.add)) }
            }
        })
    }
}

/** The quantity of an item, in a small pill at the end of its row. */
@Composable
private fun QuantityPill(quantity: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(Quantity.label(quantity), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

/** One chip per aisle of [store], with its color dot; tapping the selected one clears it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AisleChips(store: Store, selected: Long?, onSelect: (Long?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        store.aisles.forEach { a ->
            FilterChip(
                selected = selected == a.id,
                onClick = { onSelect(if (selected == a.id) null else a.id) },
                label = { Text(a.name) },
                leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(if (a.accent.isNone) MaterialTheme.colorScheme.outline else a.accent.colors().strong)) },
            )
        }
    }
}

private const val FAB_KEY = "fab-new-item"
private const val NEW_STORE_KEY = "new-store"

// Made in one place each: what they save through a screen turn is tied to the code that made them.
private fun groceryCard(vm: AppViewModel, id: Long): @Composable () -> Unit = { GroceryPeek(vm, id) }

/** The add form of the store [storeId]; null: the form of a new store first. */
private fun groceryForm(vm: AppViewModel, storeId: Long?, onCreated: (Long) -> Unit, onClose: () -> Unit): @Composable () -> Unit = {
    // The one it was opened on, after a screen turn too.
    val opened by rememberSaveable { mutableStateOf(storeId) }
    val store = opened?.let(vm::store)
    if (opened == null) NewStorePanel(vm, onCreated, onClose)
    else if (store != null) AddItemPanel(vm, store, onClose)
}

/**
 * A new store, then straight on to its list: once made, the form becomes the add form of the
 * new store, so the first items go in right away.
 */
@Composable
private fun NewStorePanel(vm: AppViewModel, onCreated: (Long) -> Unit, onClose: () -> Unit) {
    var made by rememberSaveable { mutableStateOf<Long?>(null) }
    AnimatedContent(
        made,
        transitionSpec = { fadeIn(tween(220, 90)) togetherWith fadeOut(tween(90)) using SizeTransform(clip = false) },
        label = "newStore",
    ) { id ->
        val store = id?.let(vm::store)
        if (store == null) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                NewStoreForm(vm, Modifier.padding(24.dp)) { made = it; onCreated(it) }
            }
        } else {
            AddItemPanel(vm, store, onClose)
        }
    }
}

/**
 * What a new store needs: a name (typed, or one of the usual ones) and a color. Aisles come
 * later, in the store's settings. Enter creates it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NewStoreForm(vm: AppViewModel, modifier: Modifier = Modifier, onCreated: (Long) -> Unit) {
    val haptic = rememberHaptics()
    var name by rememberSaveable { mutableStateOf("") }
    var accent by rememberSaveable(stateSaver = jsonSaver(Accent.serializer())) { mutableStateOf(Accent.presets.drop(1).random()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun create() {
        if (name.isBlank()) return
        haptic(HapticFeedbackType.Confirm)
        val id = vm.addStore(name)
        vm.updateStore(id) { it.copy(accent = accent) }
        onCreated(id)
    }
    PanelColumn(modifier.fillMaxWidth(), 16.dp, content = {
        SheetHead(Icons.Outlined.Storefront, stringResource(R.string.new_store), accent = accent)
        OutlinedTextField(
            name, { name = it },
            Modifier.fillMaxWidth().focusRequester(focus),
            placeholder = { Text(stringResource(R.string.name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { create() }),
        )
        // The usual ones, but not those already made.
        val usual = stringArrayResource(R.array.usual_stores).filter { u -> vm.stores.none { it.name.equals(u, ignoreCase = true) } }
        if (usual.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                usual.forEach { u ->
                    FilterChip(
                        selected = name == u,
                        onClick = { haptic(HapticFeedbackType.SegmentTick); name = if (name == u) "" else u },
                        label = { Text(u) },
                    )
                }
            }
        }
        AccentPicker(accent, { accent = it })
    }, actions = {
        Button(onClick = ::create, enabled = name.isNotBlank(), modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.create))
        }
    })
}

private val number = Regex("""\d+""")

/** A bare count ("3", or "×3" from older versions). */
private val bareCount = Regex("""×?\s*\d+""")

/**
 * Adds [delta] to the first number of a free-form quantity ("6", "500 g", "2 L").
 * A bare count goes 0 (empty) → 1 → 2…; a quantity with a unit never goes below 1.
 */
internal fun bump(quantity: String, delta: Int): String {
    val q = quantity.trim()
    if (bareCount.matches(q)) {
        // A number too long for an Int (pasted by mistake) is left as it is rather than crashing.
        val n = (number.find(q)?.value?.toIntOrNull() ?: return quantity) + delta
        return if (n <= 0) "" else n.toString()
    }
    val m = number.find(quantity)
    if (m == null) return if (delta > 0) (if (q.isEmpty()) "1" else "1 $q") else quantity
    val n = ((m.value.toIntOrNull() ?: return quantity) + delta).coerceAtLeast(1)
    return quantity.replaceRange(m.range, n.toString())
}

/**
 * − number + for a quantity: the number rolls up or down. [large] in the item card, small in
 * the add panel, where tapping the number lets you type a unit instead.
 */
@Composable
private fun QtyStepper(
    qty: String,
    onChange: (String) -> Unit,
    color: Color,
    large: Boolean = false,
    onTapValue: (() -> Unit)? = null,
) {
    val haptic = rememberHaptics()
    val button = if (large) 52.dp else 40.dp
    Row(verticalAlignment = Alignment.CenterVertically, modifier = if (large) Modifier.fillMaxWidth() else Modifier) {
        FilledTonalIconButton(onClick = { haptic(HapticFeedbackType.SegmentTick); onChange(bump(qty, -1)) }, modifier = Modifier.size(button)) {
            Icon(Icons.Rounded.Remove, stringResource(R.string.less))
        }
        AnimatedContent(
            qty,
            transitionSpec = {
                val up = (number.find(targetState)?.value?.toIntOrNull() ?: 0) >= (number.find(initialState)?.value?.toIntOrNull() ?: 0)
                (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith (slideOutVertically { if (up) -it else it } + fadeOut())
            },
            modifier = (if (large) Modifier.weight(1f) else Modifier.widthIn(min = 44.dp))
                .then(if (onTapValue != null) Modifier.clip(CircleShape).clickable(onClickLabel = stringResource(R.string.type_quantity), onClick = onTapValue) else Modifier),
            contentAlignment = Alignment.Center,
            label = "qty",
        ) { q ->
            Text(
                q.ifBlank { "0" },
                style = if (large) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge,
                color = color,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = if (large) Modifier.fillMaxWidth() else Modifier.padding(horizontal = 8.dp),
            )
        }
        FilledTonalIconButton(onClick = { haptic(HapticFeedbackType.SegmentTick); onChange(bump(qty, 1)) }, modifier = Modifier.size(button)) {
            Icon(Icons.Rounded.Add, stringResource(R.string.more))
        }
    }
}

/** Long-press card for an item: name, quantity stepper, aisle, cart state, delete. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroceryPeek(vm: AppViewModel, id: Long) {
    val peek = LocalPeek.current ?: return
    val haptic = rememberHaptics()
    val item = vm.grocery(id) ?: return
    val store = vm.store(item.storeId) ?: return
    val accent = store.accent.colors()
    var name by remember { mutableStateOf(item.name) }
    var qty by remember { mutableStateOf(item.quantity) }
    fun setQty(v: String) { qty = v; vm.updateGrocery(id) { it.copy(quantity = v) } }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        PanelColumn(Modifier.fillMaxWidth().padding(20.dp), 16.dp, content = {
            BasicTextField(
                name, { name = it; vm.updateGrocery(id) { g -> g.copy(name = it) } },
                textStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(accent.strong),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            // Quantity stepper: the number rolls up or down.
            QtyStepper(qty, ::setQty, accent.strong, large = true)
            OutlinedTextField(
                qty, { setQty(it) },
                label = { Text(stringResource(R.string.quantity)) },
                placeholder = { Text(stringResource(R.string.quantity_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (store.usesAisles) {
                AisleChips(store, item.aisleId) { a -> vm.updateGrocery(id) { it.copy(aisleId = a) } }
            }
        }, actions = {
            // On a narrow screen or with a large font, the buttons go on two lines rather than squeeze.
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, itemVerticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { haptic(HapticFeedbackType.Reject); vm.deleteGrocery(id); peek.close(deleted = true) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(18.dp))
                    Text(stringResource(R.string.delete), Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.toggleGrocery(id); peek.close() }) {
                    Text(if (item.checked) stringResource(R.string.back_to_list) else stringResource(R.string.in_cart))
                }
                Button(onClick = { haptic(HapticFeedbackType.Confirm); peek.close() }) { Text(stringResource(R.string.done)) }
            }
        })
    }
}

/** A store's pill, with its place if it has one. */
@Composable
private fun StoreTab(store: Store, done: Int, total: Int, selected: Boolean, onClick: () -> Unit) =
    ProgressPill(store.name, store.accent, done, total, doneLabel = stringResource(R.string.list_done), selected = selected, onClick = onClick) {
        store.place?.let { p ->
            Icon(
                if (p.trigger == PlaceTrigger.Arrive) Icons.Outlined.Place else Icons.Outlined.WrongLocation,
                stringResource(if (p.trigger == PlaceTrigger.Arrive) R.string.place_arriving else R.string.place_leaving, p.name),
                Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
    }

/** Search every store at once: tap a result to open its store, its box puts it in the cart. */
@Composable
private fun GrocerySearch(vm: AppViewModel, stores: List<Store>, active: Boolean, onClose: () -> Unit, onOpen: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val haptic = rememberHaptics()
    LaunchedEffect(Unit) { focus.requestFocus() }
    val q = query.trim().lowercase()
    val order = stores.withIndex().associate { (i, s) -> s.id to i }
    val results = if (q.isEmpty()) emptyList() else vm.groceries
        .filter { it.storeId in order && matches(it.name, q) }
        .sortedWith(compareBy({ it.checked }, { order[it.storeId] }, { it.name.lowercase() }))
    // Back by gesture: the search shrinks a little and fades under the finger, then closes.
    val pull = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    PredictiveBackHandler(enabled = active && LocalPageOnTop.current) { events ->
        try {
            events.collect { pull.snapTo(it.progress) }
        } catch (e: CancellationException) {
            scope.launch { pull.animateTo(0f) }
            throw e
        }
        onClose()
    }
    Column(
        Modifier.fillMaxSize().graphicsLayer {
            scaleX = 1f - 0.1f * pull.value
            scaleY = scaleX
            alpha = 1f - 0.5f * pull.value
            transformOrigin = TransformOrigin(0.5f, 0f)
        }.padding(horizontal = 16.dp),
    ) {
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(top = 4.dp).focusRequester(focus),
            placeholder = { Text(stringResource(R.string.search_every_store)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = CircleShape,
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp)) {
            if (q.isNotEmpty() && results.isEmpty()) item(key = "none") {
                Text(
                    stringResource(R.string.nothing_called, query.trim()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    textAlign = TextAlign.Center,
                )
            }
            itemsIndexed(results, key = { _, it -> it.id }) { i, item ->
                val index = order[item.storeId] ?: return@itemsIndexed
                val store = stores[index]
                val c = store.accent.colors()
                Surface(
                    shape = segmentShape(i, results.size),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.animateItem().padding(bottom = 2.dp).fillMaxWidth(),
                ) {
                    Row(Modifier.clickable { onOpen(index) }.padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(item.checked, {
                            haptic(if (item.checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                            Sounds.play(if (item.checked) KitSound.ItemUncheck else KitSound.ItemCheck)
                            vm.toggleGrocery(item.id)
                        }, Modifier.semantics { contentDescription = item.name })
                        StrikeText(Links.linkify(item.name, MaterialTheme.colorScheme.primary), item.checked, MaterialTheme.typography.bodyLarge, Modifier.weight(1f).padding(vertical = 14.dp))
                        if (item.quantity.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            QuantityPill(item.quantity)
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = c.container, contentColor = c.onContainer) {
                            // A long store name never squeezes the item's own.
                            Text(store.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 120.dp).padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}
