package io.github.petrf22.vernostnikarta.ui.list

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.petrf22.vernostnikarta.R
import io.github.petrf22.vernostnikarta.data.CardEntity
import io.github.petrf22.vernostnikarta.location.GeoPoint
import io.github.petrf22.vernostnikarta.location.NearbyRanker
import io.github.petrf22.vernostnikarta.ui.appContainer
import io.github.petrf22.vernostnikarta.ui.contentColorOn
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState

private const val MAX_NEARBY = 3

/** A plastic card (ISO/IEC 7810 ID-1). */
private const val CARD_ASPECT_RATIO = 1.586f

@Composable
fun CardListScreen(
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onShare: (Set<Long>) -> Unit,
    onSettings: () -> Unit,
) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val cards by container.repository.cards.collectAsStateWithLifecycle(initialValue = null)
    val usages by container.repository.usages.collectAsStateWithLifecycle(initialValue = emptyList())
    val sort by container.settings.cardSort.collectAsStateWithLifecycle(initialValue = null)
    val layout by container.settings.cardLayout.collectAsStateWithLifecycle(initialValue = null)
    val locale = LocalConfiguration.current.locales[0]
    val locationEnabled by container.settings.locationEnabled.collectAsStateWithLifecycle(initialValue = false)

    var query by rememberSaveable { mutableStateOf("") }

    // Picking cards to share.
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    fun stopSelecting() {
        selecting = false
        selected = emptySet()
    }
    fun openOrToggle(id: Long) {
        if (selecting) selected = if (id in selected) selected - id else selected + id else onOpen(id)
    }
    BackHandler(enabled = selecting) { stopSelecting() }

    // Local copy of the list in the custom order, so that dragging feels instant; the database follows when the drag ends.
    var ordered by remember { mutableStateOf(emptyList<CardEntity>()) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(cards) { if (!dragging) ordered = cards.orEmpty() }

    var here by remember { mutableStateOf<GeoPoint?>(null) }
    LifecycleResumeEffect(locationEnabled) {
        val job = scope.launch { here = if (locationEnabled) container.location.current() else null }
        onPauseOrDispose { job.cancel() }
    }
    val nearby = remember(here, usages, ordered) {
        val point = here ?: return@remember emptyList()
        NearbyRanker.rank(usages, point, System.currentTimeMillis())
            .mapNotNull { id -> ordered.firstOrNull { it.id == id } }
            .take(MAX_NEARBY)
    }

    val listState = rememberLazyGridState()
    // The location arrives after the list; the grid would keep its first item in place and leave the
    // new "Nearby" section scrolled out above it.
    val wasAtTop = remember(nearby) {
        Snapshot.withoutReadObservation {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }
    LaunchedEffect(nearby) { if (wasAtTop) listState.requestScrollToItem(0) }
    val reorderState = rememberReorderableLazyGridState(listState) { from, to ->
        val fromIndex = ordered.indexOfFirst { it.id == from.key }
        val toIndex = ordered.indexOfFirst { it.id == to.key }
        if (fromIndex >= 0 && toIndex >= 0) {
            ordered = ordered.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
        }
    }

    Scaffold(
        topBar = {
            if (selecting) {
                val visible = filterCards(ordered, query).map { it.id }
                SelectionBar(
                    count = selected.size,
                    onClose = { stopSelecting() },
                    onSelectAll = {
                        selected = if (selected.containsAll(visible)) selected - visible.toSet() else selected + visible
                    },
                    onShare = {
                        val ids = selected
                        stopSelecting()
                        onShare(ids)
                    },
                )
            } else TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    if (cards?.isNotEmpty() == true) {
                        IconButton(onClick = { selecting = true }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
                        }
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
            )
        },
        floatingActionButton = {
            if (!selecting) FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_card))
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (cards?.isEmpty() == true) {
                EmptyState(stringResource(R.string.no_cards))
                return@Column
            }
            val currentSort = sort ?: return@Column
            val currentLayout = layout ?: return@Column
            // The first frame after returning here; an empty grid would lose the scroll position.
            if (ordered.isEmpty()) return@Column
            SearchField(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
            val searching = query.isNotBlank()
            val filtered = remember(ordered, query) { filterCards(ordered, query) }
            if (searching && filtered.isEmpty()) {
                EmptyState(stringResource(R.string.no_results))
                return@Column
            }
            val sorted = remember(ordered, currentSort, locale) { sortCards(ordered, currentSort, locale) }
            val spacing = if (currentLayout == CardLayout.COMPACT) 6.dp else 10.dp
            LazyVerticalGrid(
                columns = if (currentLayout == CardLayout.TILES) GridCells.Adaptive(150.dp) else GridCells.Fixed(1),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(spacing),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (searching) {
                    items(filtered, key = { it.id }) { card ->
                        CardTile(
                            card = card,
                            layout = currentLayout,
                            onClick = { openOrToggle(card.id) },
                            selected = if (selecting) card.id in selected else null,
                        )
                    }
                } else {
                    if (nearby.isNotEmpty() && !selecting) {
                        item(key = "header-nearby", span = { GridItemSpan(maxLineSpan) }) {
                            SectionHeader(stringResource(R.string.nearby))
                        }
                        items(nearby, key = { "nearby-${it.id}" }) { card ->
                            CardTile(card, currentLayout, onClick = { onOpen(card.id) })
                        }
                    }
                    item(key = "header-all", span = { GridItemSpan(maxLineSpan) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader(stringResource(R.string.all_cards), Modifier.weight(1f))
                            SortMenu(currentSort) { scope.launch { container.settings.setCardSort(it) } }
                            LayoutMenu(currentLayout) { scope.launch { container.settings.setCardLayout(it) } }
                        }
                    }
                    items(sorted, key = { it.id }) { card ->
                        ReorderableItem(reorderState, key = card.id) { isDragging ->
                            CardTile(
                                card = card,
                                layout = currentLayout,
                                onClick = { openOrToggle(card.id) },
                                selected = if (selecting) card.id in selected else null,
                                lifted = isDragging,
                                modifier = Modifier.longPressDraggableHandle(
                                    enabled = currentSort == CardSort.CUSTOM && !selecting,
                                    onDragStarted = { dragging = true },
                                    onDragStopped = {
                                        val ids = ordered.map { it.id }
                                        scope.launch {
                                            container.repository.reorder(ids)
                                            dragging = false
                                        }
                                    },
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionBar(count: Int, onClose: () -> Unit, onSelectAll: () -> Unit, onShare: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.selected_count, count), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel))
            }
        },
        actions = {
            TextButton(onClick = onSelectAll) { Text(stringResource(R.string.select_all)) }
            IconButton(onClick = onShare, enabled = count > 0) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
            }
        },
    )
}

@StringRes
private fun CardSort.label(): Int = when (this) {
    CardSort.CUSTOM -> R.string.sort_custom
    CardSort.NAME -> R.string.sort_name
    CardSort.MOST_USED -> R.string.sort_most_used
    CardSort.RECENT -> R.string.sort_recent
}

@StringRes
private fun CardLayout.label(): Int = when (this) {
    CardLayout.LIST -> R.string.layout_list
    CardLayout.COMPACT -> R.string.layout_compact
    CardLayout.TILES -> R.string.layout_tiles
}

@DrawableRes
private fun CardLayout.icon(): Int = when (this) {
    CardLayout.LIST -> R.drawable.ic_layout_list
    CardLayout.COMPACT -> R.drawable.ic_layout_compact
    CardLayout.TILES -> R.drawable.ic_layout_tiles
}

@Composable
private fun SortMenu(current: CardSort, onPick: (CardSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Icon(
                painterResource(R.drawable.ic_sort),
                contentDescription = stringResource(R.string.sort),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(20.dp),
            )
            Text(stringResource(current.label()))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CardSort.entries.forEach { item ->
                DropdownMenuItem(
                    text = { Text(stringResource(item.label())) },
                    trailingIcon = if (item == current) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    modifier = Modifier.semantics { selected = item == current },
                    onClick = {
                        expanded = false
                        onPick(item)
                    },
                )
            }
        }
    }
}

@Composable
private fun LayoutMenu(current: CardLayout, onPick: (CardLayout) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(current.icon()), contentDescription = stringResource(R.string.layout))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CardLayout.entries.forEach { item ->
                DropdownMenuItem(
                    text = { Text(stringResource(item.label())) },
                    leadingIcon = { Icon(painterResource(item.icon()), contentDescription = null) },
                    trailingIcon = if (item == current) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    modifier = Modifier.semantics { selected = item == current },
                    onClick = {
                        expanded = false
                        onPick(item)
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear_search))
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 4.dp, start = 4.dp),
    )
}

@Composable
private fun EmptyState(text: String) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** @param selected null = the list is not in the selection mode */
@Composable
private fun CardTile(
    card: CardEntity,
    layout: CardLayout,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lifted: Boolean = false,
    selected: Boolean? = null,
) {
    Box(modifier) {
        CardSurface(card, layout, onClick, lifted, selected)
        if (selected != null) {
            SelectionMark(
                selected,
                Modifier
                    .align(if (layout == CardLayout.TILES) Alignment.TopEnd else Alignment.CenterEnd)
                    .padding(10.dp),
            )
        }
    }
}

@Composable
private fun SelectionMark(selected: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .size(24.dp)
            .background(if (selected) scheme.primary else scheme.surface, CircleShape)
            .border(2.dp, if (selected) scheme.onPrimary else scheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CardSurface(card: CardEntity, layout: CardLayout, onClick: () -> Unit, lifted: Boolean, selected: Boolean?) {
    val color = Color(card.color)
    // Keeps the text clear of the selection mark.
    val markSpace = if (selected != null) 28.dp else 0.dp
    Surface(
        onClick = onClick,
        color = color,
        contentColor = contentColorOn(color),
        shape = RoundedCornerShape(if (layout == CardLayout.COMPACT) 12.dp else 16.dp),
        shadowElevation = if (lifted) 10.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { if (selected != null) this.selected = selected }
            .then(
                when (layout) {
                    CardLayout.LIST -> Modifier.heightIn(min = 76.dp)
                    CardLayout.COMPACT -> Modifier.heightIn(min = 48.dp)
                    CardLayout.TILES -> Modifier.aspectRatio(CARD_ASPECT_RATIO)
                },
            ),
    ) {
        when (layout) {
            CardLayout.COMPACT -> Row(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp + markSpace, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CardName(card, Modifier.weight(1f))
                if (card.note.isNotBlank()) CardNote(card, Modifier.weight(1f, fill = false))
            }

            CardLayout.LIST -> Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp + markSpace, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                CardName(card)
                if (card.note.isNotBlank()) CardNote(card)
            }

            CardLayout.TILES -> Column(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp + markSpace, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                CardName(card, maxLines = 2)
                if (card.note.isNotBlank()) CardNote(card)
            }
        }
    }
}

@Composable
private fun CardName(card: CardEntity, modifier: Modifier = Modifier, maxLines: Int = 1) {
    Text(
        text = card.name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun CardNote(card: CardEntity, modifier: Modifier = Modifier) {
    Text(
        text = card.note,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
