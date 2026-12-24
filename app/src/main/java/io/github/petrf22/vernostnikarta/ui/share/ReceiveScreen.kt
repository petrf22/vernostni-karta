package io.github.petrf22.vernostnikarta.ui.share

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.petrf22.vernostnikarta.R
import io.github.petrf22.vernostnikarta.backup.BackupCodec
import io.github.petrf22.vernostnikarta.share.PendingShare
import io.github.petrf22.vernostnikarta.share.ShareCard
import io.github.petrf22.vernostnikarta.share.ShareCodec
import io.github.petrf22.vernostnikarta.share.ShareMerge
import io.github.petrf22.vernostnikarta.ui.DEFAULT_CARD_COLOR
import io.github.petrf22.vernostnikarta.ui.appContainer
import kotlinx.coroutines.launch

/**
 * Preview of cards from somebody else; nothing is stored until the user confirms.
 * @param code a scanned share code, or empty
 * @param fileId a file in AppContainer.pendingShares, used when there is no code
 */
@Composable
fun ReceiveScreen(code: String, fileId: String, onBack: () -> Unit, onAdded: () -> Unit) {
    val container = appContainer()
    val existing by container.repository.cards.collectAsStateWithLifecycle(initialValue = null)
    val pending = remember(code, fileId) {
        if (code.isEmpty()) container.pendingShares[fileId] else PendingShare(runCatching { ShareCodec.decodeQr(code) }.getOrNull())
    }
    // The system killed the app in the meantime and the file is gone.
    LaunchedEffect(pending) { if (pending == null) onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.receive_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val known = existing
        if (pending == null || known == null) return@Scaffold
        val incoming = pending.incoming
        if (incoming == null) {
            Message(stringResource(R.string.receive_invalid), Modifier.padding(padding))
            return@Scaffold
        }
        val fresh = remember(known, incoming) { ShareMerge.newIndices(known, incoming.cards) }
        CardPicker(
            cards = incoming.cards,
            fresh = fresh,
            hint = if (incoming.fromBackup) stringResource(R.string.receive_from_backup) else null,
            onAdded = onAdded,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
private fun CardPicker(
    cards: List<ShareCard>,
    fresh: Set<Int>,
    hint: String?,
    onAdded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val container = appContainer()
    val scope = rememberCoroutineScope()
    // Another file may arrive while this screen is open; its cards start all checked again.
    var unchecked by rememberSaveable(cards.hashCode()) { mutableStateOf(emptySet<Int>()) }
    var saving by remember { mutableStateOf(false) }
    val picked = fresh - unchecked

    Column(modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f)) {
            if (hint != null) {
                item {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            itemsIndexed(cards) { index, card ->
                val isNew = index in fresh
                val toggle = { unchecked = if (index in unchecked) unchecked - index else unchecked + index }
                ListItem(
                    leadingContent = {
                        val color = Color(BackupCodec.hexToColor(card.color) ?: DEFAULT_CARD_COLOR)
                        Box(
                            Modifier
                                .size(width = 40.dp, height = 26.dp)
                                .background(color, RoundedCornerShape(5.dp)),
                        )
                    },
                    headlineContent = { Text(card.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Column {
                            Text(card.code, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (card.note.isNotBlank()) Text(card.note, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    trailingContent = {
                        if (isNew) {
                            Checkbox(checked = index in picked, onCheckedChange = { toggle() })
                        } else {
                            Text(stringResource(R.string.receive_have))
                        }
                    },
                    modifier = Modifier.clickable(enabled = isNew) { toggle() },
                )
            }
        }
        Button(
            enabled = picked.isNotEmpty() && !saving,
            onClick = {
                saving = true
                val chosen = picked.map { cards[it] }
                scope.launch {
                    val message = try {
                        val count = container.repository.addShared(chosen)
                        resources.getQuantityString(R.plurals.receive_done, count, count)
                    } catch (e: android.database.SQLException) {
                        saving = false
                        Toast.makeText(context, R.string.receive_failed, Toast.LENGTH_LONG).show()
                        return@launch
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    onAdded()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) { Text(stringResource(if (fresh.isEmpty()) R.string.receive_nothing_new else R.string.receive_add)) }
    }
}

@Composable
private fun Message(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}
