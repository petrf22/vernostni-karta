package io.github.petrf22.vernostnikarta.ui.share

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.petrf22.vernostnikarta.R
import io.github.petrf22.vernostnikarta.barcode.CodeFormat
import io.github.petrf22.vernostnikarta.share.ShareCodec
import io.github.petrf22.vernostnikarta.share.ShareSender
import io.github.petrf22.vernostnikarta.share.toShareCard
import io.github.petrf22.vernostnikarta.ui.appContainer
import io.github.petrf22.vernostnikarta.ui.components.BarcodeView
import io.github.petrf22.vernostnikarta.ui.components.BrightScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Hands the picked cards over: as a file through another app, or as a QR code for a phone nearby. */
@Composable
fun ShareScreen(cardIds: Set<Long>, onBack: () -> Unit) {
    val context = LocalContext.current
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val allCards by container.repository.cards.collectAsStateWithLifecycle(initialValue = null)
    val maxBrightness by container.settings.maxBrightness.collectAsStateWithLifecycle(initialValue = false)
    var includeNotes by rememberSaveable { mutableStateOf(false) }

    val cards = remember(allCards, cardIds) { allCards?.filter { it.id in cardIds } }
    LaunchedEffect(cards) { if (cards?.isEmpty() == true) onBack() }

    val title = stringResource(R.string.share_title)
    val failed = stringResource(R.string.share_failed)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (cards.isNullOrEmpty()) return@Scaffold
        val shared = remember(cards, includeNotes) { cards.map { it.toShareCard(includeNotes) } }
        val qr = remember(shared) { ShareCodec.encodeQr(shared) }
        val refused = remember(shared) { shared.filterNot(ShareCodec::isShareable) }
        if (qr != null) BrightScreen(maxBrightness)
        BoxWithConstraints(Modifier.padding(padding)) {
            // The whole code must be visible at once, in landscape too, or the other phone cannot read it.
            val qrSize = minOf(480.dp, maxHeight - 16.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = cards.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                if (cards.any { it.note.isNotBlank() }) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.share_notes)) },
                        trailingContent = { Switch(checked = includeNotes, onCheckedChange = { includeNotes = it }) },
                        modifier = Modifier.clickable { includeNotes = !includeNotes },
                    )
                }
                if (refused.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.share_refused, refused.joinToString(", ") { it.name.take(50) }),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    return@Column
                }
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                ShareSender.send(context, shared, title)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                snackbar.showSnackbar(failed)
                            }
                        }
                    },
                ) { Text(stringResource(R.string.share_send_file)) }
                Text(
                    text = stringResource(if (qr != null) R.string.share_qr_hint else R.string.share_qr_too_big),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                if (qr != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .widthIn(max = qrSize)
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    ) {
                        BarcodeView(
                            code = qr,
                            format = CodeFormat.QR_CODE,
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
