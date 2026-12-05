package app.untitlednotes.ui.groceries

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.toShape
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import app.untitlednotes.ui.components.popOut
import app.untitlednotes.ui.components.popIn
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableIntStateOf
import app.untitlednotes.ui.components.LocalBlast
import app.untitlednotes.ui.components.ConfirmDeleteButton
import app.untitlednotes.ui.components.AddFab
import app.untitlednotes.ui.components.addFabColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.data.GroceryItem
import app.untitlednotes.data.Store
import app.untitlednotes.system.Sounds
import app.untitlednotes.ui.components.EmptyState
import app.untitlednotes.ui.components.LocalBottomChrome
import app.untitlednotes.ui.components.SectionHeader
import app.untitlednotes.ui.components.StrikeText
import app.untitlednotes.ui.components.enterStagger
import app.untitlednotes.ui.components.fabLift
import app.untitlednotes.ui.components.rememberEntrance
import app.untitlednotes.ui.components.rememberHaptics
import app.untitlednotes.ui.components.segmentShape
import app.untitlednotes.ui.theme.colors
import app.untitlednotes.ui.theme.Accent
import app.untitlednotes.ui.components.BigTitle
import app.untitlednotes.ui.components.EdgeBounce
import app.untitlednotes.ui.components.eagerPagerFling
import app.untitlednotes.ui.components.LocalPeek
import app.untitlednotes.ui.components.peekSource
import app.untitlednotes.ui.components.rememberPeekOpener
import app.untitlednotes.ui.components.statusBarTop
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import app.untitlednotes.ui.components.IconSwap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import app.untitlednotes.data.itemsToBuy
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

    // In-store mode (setting): keep the screen on while this tab is visible.
    val view = LocalView.current
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(pager.currentPage) { if (active) haptic(HapticFeedbackType.SegmentTick) }

    // The last item of the store shown goes in the cart: "ka-ching" (its pill celebrates).
    // Only a real finish counts (one more item in the cart), not a store switch or a deletion.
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
            if (now != null && was != null && now.first == was.first && was.second > 0 && now.second == 0 && now.third > was.third) {
                haptic(HapticFeedbackType.Confirm)
                Sounds.play(Sounds.Effect.Checkout)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().nestedScroll(edgeBounce)) {
            val left = vm.groceries.count { !it.checked }
            val total = vm.groceries.size
            BigTitle(
                "Groceries",
                Modifier.padding(top = statusBarTop()).padding(horizontal = 16.dp),
                subtitle = if (total == 0) "No items yet" else if (left == 0) "Nothing to buy" else itemsToBuy(left),
                progress = total.takeIf { it > 0 }?.let { (total - left).toFloat() / it },
            ) {
                if (stores.isNotEmpty()) IconButton(onClick = { searching = !searching }) {
                    IconSwap(searching) { if (it) Icon(Icons.Rounded.Close, "Close search") else Icon(Icons.Rounded.Search, "Search every store") }
                }
                IconButton(onClick = onStores) { Icon(Icons.Outlined.Storefront, "Manage stores") }
            }
            if (searching && stores.isNotEmpty()) {
                GrocerySearch(vm, stores, onClose = { searching = false }) { i ->
                    searching = false
                    scope.launch { pager.scrollToPage(i) }
                }
                return@Column
            }
            if (stores.isEmpty()) {
                // Names the first store right here, then the list is ready for items
                // (aisles and color stay in Manage stores).
                var naming by rememberSaveable { mutableStateOf(false) }
                EmptyState(Icons.Outlined.Storefront, "No stores yet")
                Button(onClick = { naming = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Rounded.Add, null)
                    Text("Create a store", Modifier.padding(start = 8.dp))
                }
                if (naming) NameDialog("New store", "", onDismiss = { naming = false }) { name ->
                    naming = false
                    vm.addStore(name)
                }
                return@Column
            }
            // Store tabs: rounded pills, the selected one filled with the store color.
            // The row scrolls itself to the selected store. (Not bringIntoView: that request
            // also bubbled up to the tab pager and jumped the whole app to Groceries.)
            val tabs = rememberLazyListState()
            LaunchedEffect(pager.currentPage) {
                if (tabs.layoutInfo.visibleItemsInfo.none { it.index == pager.currentPage && it.offset >= 0 && it.offset + it.size <= tabs.layoutInfo.viewportEndOffset }) {
                    tabs.animateScrollToItem((pager.currentPage - 1).coerceAtLeast(0))
                }
            }
            LazyRow(
                state = tabs,
                modifier = Modifier.fillMaxWidth().graphicsLayer { translationX = edgeBounce.offset.value * 0.6f },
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
            }
            HorizontalPager(
                state = pager,
                flingBehavior = eagerPagerFling(pager),
                modifier = Modifier.fillMaxSize().graphicsLayer { translationX = edgeBounce.offset.value },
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
                val store = stores[pager.currentPage.coerceAtMost(stores.lastIndex)]
                openPeek(FAB_KEY, fabColor, 16.dp) { AddItemPanel(vm, store, onClose = { peek?.close() }) }
                AddRequest.tab = null
            }
        }
        if (stores.isNotEmpty() && !searching) {
            AddFab(
                "Add item",
                open = peek?.key == FAB_KEY,
                onClick = {
                    val store = stores[pager.currentPage.coerceAtMost(stores.lastIndex)]
                    openPeek(FAB_KEY, fabColor, 16.dp) { AddItemPanel(vm, store, onClose = { peek?.close() }) }
                },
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
    val entrance = rememberEntrance()

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = LocalBottomChrome.current.listPadding + 96.dp),
    ) {
        if (items.isEmpty()) {
            item(key = "empty") { EmptyState(Icons.Outlined.ShoppingCart, "List is empty") }
        }
        var index = 0
        if (store.usesAisles) {
            val byAisle = toBuy.groupBy { it.aisleId }
            store.aisles.forEach { aisle ->
                byAisle[aisle.id]?.let { group(it, "a-${aisle.id}", aisle.name, aisle.accent, vm, store, index, entrance); index += it.size + 1 }
            }
            (toBuy.filter { item -> store.aisles.none { it.id == item.aisleId } }).takeIf { it.isNotEmpty() }
                ?.let { group(it, "a-none", "Other", Accent.None, vm, store, index, entrance) }
        } else if (toBuy.isNotEmpty()) {
            group(toBuy, "all", null, Accent.None, vm, store, 0, entrance)
        }
        if (inCart.isNotEmpty()) {
            item(key = "cart-h") {
                // Same Clear as completed tasks: the button arms, then the shredder takes the cart.
                val blast = LocalBlast.current
                val paper = store.accent.colors()
                SectionHeader("In cart · ${inCart.size}", Modifier.animateItem()) {
                    ConfirmDeleteButton(
                        label = "Clear",
                        armedLabel = "Tap again to clear",
                        requireConfirm = false,
                        onConfirm = {
                            val removed = vm.clearChecked(store.id)
                            blast?.show(
                                if (removed.size == 1) "1 item cleared" else "${removed.size} items cleared",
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
    val alpha by animateFloatAsState(if (shownChecked) 0.55f else 1f, label = "alpha")
    val toggle = {
        if (!pending) {
            pending = true
            haptic(if (shownChecked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            Sounds.play(if (shownChecked) Sounds.Effect.ItemUncheck else Sounds.Effect.ItemCheck)
            shownChecked = !shownChecked
            // In the store's scope: the change still happens if the row leaves the screen meanwhile.
            vm.scope.launch { delay(320); vm.toggleGrocery(item.id) }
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
                    onClick = { openPeek("grocery-${item.id}", rowColor, 20.dp) { GroceryPeek(vm, store, item.id) } },
                    onLongClick = { openPeek("grocery-${item.id}", rowColor, 20.dp) { GroceryPeek(vm, store, item.id) } },
                )
                .padding(start = 4.dp, end = 16.dp)
                .graphicsLayer { this.alpha = alpha },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = shownChecked, onCheckedChange = { toggle() })
            StrikeText(item.name, shownChecked, MaterialTheme.typography.bodyLarge, Modifier.weight(1f).padding(vertical = 14.dp))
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
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var aisleId by remember { mutableStateOf<Long?>(null) }
    var typing by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val accent = store.accent.colors()

    fun add() {
        if (name.isBlank()) return
        haptic(HapticFeedbackType.Confirm)
        vm.addGrocery(store.id, name, quantity, aisleId)
        // Stay open for fast multi-item entry.
        name = ""; quantity = ""; typing = false
        focus.requestFocus()
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Add to ${store.name}", style = MaterialTheme.typography.titleLarge, color = accent.strong)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(name, { name = it }, Modifier.weight(1f).focusRequester(focus), placeholder = { Text("Item") }, singleLine = true)
                // Small stepper like the item card's; tap the number to type a unit ("500 g").
                AnimatedContent(typing, label = "qtyMode") { edit ->
                    if (edit) {
                        val qtyFocus = remember { FocusRequester() }
                        LaunchedEffect(Unit) { qtyFocus.requestFocus() }
                        OutlinedTextField(
                            quantity, { quantity = it },
                            Modifier.width(120.dp).focusRequester(qtyFocus),
                            placeholder = { Text("500 g") }, singleLine = true,
                        )
                    } else {
                        QtyStepper(quantity, { quantity = it }, accent.strong, onTapValue = { typing = true })
                    }
                }
            }
            val suggestions = vm.suggestions(store.id, name)
            if (suggestions.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { s ->
                        SuggestionChip(
                            onClick = { name = s.name; aisleId = s.aisleId; if (quantity.isBlank()) quantity = s.quantity },
                            label = { Text(s.name) },
                        )
                    }
                }
            }
            if (store.usesAisles) {
                Text("Aisle", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AisleChips(store, aisleId) { aisleId = it }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClose) { Text("Done") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = ::add, enabled = name.isNotBlank()) { Text("Add") }
            }
        }
    }
}

/** The quantity of an item, in a small pill at the end of its row. */
@Composable
private fun QuantityPill(quantity: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(quantity, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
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
            Icon(Icons.Rounded.Remove, "Less")
        }
        AnimatedContent(
            qty,
            transitionSpec = {
                val up = (number.find(targetState)?.value?.toIntOrNull() ?: 0) >= (number.find(initialState)?.value?.toIntOrNull() ?: 0)
                (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith (slideOutVertically { if (up) -it else it } + fadeOut())
            },
            modifier = (if (large) Modifier.weight(1f) else Modifier.widthIn(min = 44.dp))
                .then(if (onTapValue != null) Modifier.clip(CircleShape).clickable(onClickLabel = "Type a quantity", onClick = onTapValue) else Modifier),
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
            Icon(Icons.Rounded.Add, "More")
        }
    }
}

/** Long-press card for an item: name, quantity stepper, aisle, cart state, delete. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroceryPeek(vm: AppViewModel, store: Store, id: Long) {
    val peek = LocalPeek.current ?: return
    val haptic = rememberHaptics()
    val item = vm.grocery(id) ?: return
    val accent = store.accent.colors()
    var name by remember { mutableStateOf(item.name) }
    var qty by remember { mutableStateOf(item.quantity) }
    fun setQty(v: String) { qty = v; vm.updateGrocery(id) { it.copy(quantity = v) } }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                label = { Text("Quantity") },
                placeholder = { Text("e.g. 6, 500 g, 2 L") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (store.usesAisles) {
                AisleChips(store, item.aisleId) { a -> vm.updateGrocery(id) { it.copy(aisleId = a) } }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { haptic(HapticFeedbackType.Reject); vm.deleteGrocery(id); peek.close(deleted = true) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(18.dp))
                    Text("Delete", Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.toggleGrocery(id); peek.close() }) {
                    Text(if (item.checked) "Back to list" else "In cart")
                }
                Button(onClick = { haptic(HapticFeedbackType.Confirm); peek.close() }) { Text("Done") }
            }
        }
    }
}

/**
 * A store pill. It fills with the store's color as items go in the cart; when the last one
 * does, a cookie-shaped check pops in and the pill bounces.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StoreTab(store: Store, done: Int, total: Int, selected: Boolean, onClick: () -> Unit) {
    val complete = total > 0 && done == total
    val fill by animateFloatAsState(
        if (total == 0) 0f else done.toFloat() / total,
        MaterialTheme.motionScheme.slowSpatialSpec(), label = "tabFill",
    )
    val bounce = remember { Animatable(1f) }
    val wasComplete = remember { mutableStateOf(complete) }
    LaunchedEffect(complete) {
        if (complete && !wasComplete.value) {
            bounce.snapTo(1.18f)
            bounce.animateTo(1f, spring(dampingRatio = 0.32f, stiffness = 380f))
        }
        wasComplete.value = complete
    }
    val c = store.accent.colors()
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (selected) (if (store.accent.isNone) scheme.secondaryContainer else c.container) else scheme.surface,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "tabBg",
    )
    val fg by animateColorAsState(
        if (selected) (if (store.accent.isNone) scheme.onSecondaryContainer else c.onContainer) else scheme.onSurfaceVariant,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "tabFg",
    )
    val ink = if (store.accent.isNone) scheme.primary else c.strong
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        contentColor = fg,
        border = if (selected) null else BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.graphicsLayer { scaleX = bounce.value; scaleY = bounce.value },
    ) {
        Row(
            Modifier
                .drawBehind { if (fill > 0f) drawRect(ink.copy(alpha = 0.18f), size = size.copy(width = size.width * fill)) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(store.name, style = MaterialTheme.typography.labelLarge)
            AnimatedVisibility(
                complete,
                enter = popIn() + expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = popOut() + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                val spin by animateFloatAsState(if (complete) 0f else -120f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "spin")
                Row {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = spin }
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(ink),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, "List done", Modifier.size(13.dp), tint = if (store.accent.isNone) scheme.onPrimary else c.container)
                    }
                }
            }
        }
    }
}


/** Search every store at once: tap a result to open its store, its box puts it in the cart. */
@Composable
private fun GrocerySearch(vm: AppViewModel, stores: List<Store>, onClose: () -> Unit, onOpen: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val haptic = rememberHaptics()
    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler(onBack = onClose)
    val q = query.trim().lowercase()
    val order = stores.withIndex().associate { (i, s) -> s.id to i }
    val results = if (q.isEmpty()) emptyList() else vm.groceries
        .filter { it.storeId in order && matches(it.name, q) }
        .sortedWith(compareBy({ it.checked }, { order[it.storeId] }, { it.name.lowercase() }))
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(top = 4.dp).focusRequester(focus),
            placeholder = { Text("Search every store") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = CircleShape,
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp)) {
            if (q.isNotEmpty() && results.isEmpty()) item(key = "none") {
                Text(
                    "Nothing called \"${query.trim()}\" in your stores",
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
                            Sounds.play(if (item.checked) Sounds.Effect.ItemUncheck else Sounds.Effect.ItemCheck)
                            vm.toggleGrocery(item.id)
                        })
                        StrikeText(item.name, item.checked, MaterialTheme.typography.bodyLarge, Modifier.weight(1f).padding(vertical = 14.dp))
                        if (item.quantity.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            QuantityPill(item.quantity)
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = c.container, contentColor = c.onContainer) {
                            Text(store.name, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}
