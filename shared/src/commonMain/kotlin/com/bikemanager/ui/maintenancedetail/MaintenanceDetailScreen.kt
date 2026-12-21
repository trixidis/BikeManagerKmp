package com.bikemanager.ui.maintenancedetail

import io.github.aakira.napier.Napier
import com.bikemanager.presentation.error.UiError
import com.bikemanager.ui.share.rememberShareSheet
import com.bikemanager.ui.error.loadText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import bikemanager.shared.generated.resources.Res
import bikemanager.shared.generated.resources.back
import bikemanager.shared.generated.resources.cancel
import bikemanager.shared.generated.resources.delete
import bikemanager.shared.generated.resources.invoice
import bikemanager.shared.generated.resources.invoice_delete
import bikemanager.shared.generated.resources.invoice_delete_message
import bikemanager.shared.generated.resources.invoice_deleted
import bikemanager.shared.generated.resources.invoice_import
import bikemanager.shared.generated.resources.invoice_local_only
import bikemanager.shared.generated.resources.invoice_none
import bikemanager.shared.generated.resources.invoice_none_hint
import bikemanager.shared.generated.resources.invoice_pages
import bikemanager.shared.generated.resources.invoice_replace
import bikemanager.shared.generated.resources.invoice_replace_import
import bikemanager.shared.generated.resources.invoice_replace_scan
import bikemanager.shared.generated.resources.invoice_saved
import bikemanager.shared.generated.resources.invoice_scan
import bikemanager.shared.generated.resources.invoice_share
import bikemanager.shared.generated.resources.maintenance_date
import bikemanager.shared.generated.resources.maintenance_value
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.presentation.maintenancedetail.InvoiceState
import com.bikemanager.presentation.maintenancedetail.MaintenanceDetailEvent
import com.bikemanager.presentation.maintenancedetail.MaintenanceDetailViewModel
import com.bikemanager.ui.components.PremiumSnackbarHost
import com.bikemanager.ui.components.SnackbarType
import com.bikemanager.ui.components.formatDate
import com.bikemanager.ui.components.formatMaintenanceValue
import com.bikemanager.ui.navigation.LocalNavController
import com.bikemanager.ui.theme.AccentBlue
import com.bikemanager.ui.theme.AccentOrange
import com.bikemanager.ui.theme.AccentTeal
import com.bikemanager.ui.theme.Dimens
import com.bikemanager.ui.theme.Gradients
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Stateful entry point: wires the ViewModel, the platform scanner and the snackbar events.
 */
@Composable
fun MaintenanceDetailScreenContent(
    maintenanceId: String,
    bikeName: String,
    maintenanceName: String,
    value: Float,
    date: Long,
    countingMethod: CountingMethod,
    viewModel: MaintenanceDetailViewModel = koinViewModel { parametersOf(maintenanceId) }
) {
    val navController = LocalNavController.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scanner = rememberInvoiceScanner(
        onPagesCaptured = viewModel::onPagesCaptured,
        onError = viewModel::onScannerError
    )

    val savedText = stringResource(Res.string.invoice_saved)
    val deletedText = stringResource(Res.string.invoice_deleted)
    val shareSheet = rememberShareSheet()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val message = when (event) {
                MaintenanceDetailEvent.InvoiceSaved -> savedText
                MaintenanceDetailEvent.InvoiceDeleted -> deletedText
                is MaintenanceDetailEvent.ShowError -> event.error.loadText()
                is MaintenanceDetailEvent.ShareInvoice -> runCatching { shareSheet.share(event.files, event.title) }
                    .onFailure { Napier.e(it) { "Could not open the share sheet" } }
                    .exceptionOrNull()?.let { UiError.UNKNOWN.loadText() }
            }
            if (message != null) snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    MaintenanceDetailScreen(
        bikeName = bikeName,
        maintenanceName = maintenanceName,
        valueText = if (value >= 0) formatMaintenanceValue(value, countingMethod) else "—",
        dateText = if (date > 0) formatDate(date) else "—",
        invoice = uiState.invoice,
        isSaving = uiState.isSaving,
        snackbarHostState = snackbarHostState,
        onBackClick = { navController.popBackStack() },
        onScanClick = scanner::scan,
        onImportClick = scanner::importFromGallery,
        onShareClick = { viewModel.shareInvoice(maintenanceName) },
        onDeleteInvoice = viewModel::deleteInvoice,
        getSnackbarType = { message ->
            if (message == savedText || message == deletedText) SnackbarType.SUCCESS else SnackbarType.ERROR
        }
    )
}

/**
 * Detail of a done maintenance: reading, date and the attached invoice.
 * Stateless so it can be previewed and screenshot-tested.
 */
@Composable
fun MaintenanceDetailScreen(
    bikeName: String,
    maintenanceName: String,
    valueText: String,
    dateText: String,
    invoice: InvoiceState,
    isSaving: Boolean,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onScanClick: () -> Unit,
    onImportClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteInvoice: () -> Unit,
    getSnackbarType: (String) -> SnackbarType = { SnackbarType.INFO }
) {
    var viewerPage by remember { mutableStateOf<Int?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            PremiumSnackbarHost(
                hostState = snackbarHostState,
                getSnackbarType = getSnackbarType
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            DetailHeader(bikeName = bikeName, title = maintenanceName, onBackClick = onBackClick)

            Column(
                modifier = Modifier
                    .padding(horizontal = Dimens.Space2xl)
                    .padding(bottom = Dimens.Space3xl)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXl)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)) {
                    StatTile(
                        label = stringResource(Res.string.maintenance_value),
                        value = valueText,
                        accent = AccentOrange,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = stringResource(Res.string.maintenance_date),
                        value = dateText,
                        accent = AccentBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                InvoiceSectionTitle(
                    showActions = invoice is InvoiceState.Attached && !isSaving,
                    onScanClick = onScanClick,
                    onImportClick = onImportClick,
                    onDeleteClick = { showDeleteConfirm = true }
                )

                when (invoice) {
                    InvoiceState.Loading -> InvoiceLoadingCard()
                    InvoiceState.None -> if (isSaving) InvoiceLoadingCard() else EmptyInvoiceCard(onScanClick, onImportClick)
                    is InvoiceState.Attached -> AttachedInvoiceCard(
                        invoice = invoice,
                        isSaving = isSaving,
                        onOpen = { viewerPage = 0 },
                        onShareClick = onShareClick
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(Dimens.SpaceSm))
                    Text(
                        text = stringResource(Res.string.invoice_local_only),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    val attached = invoice as? InvoiceState.Attached
    val page = viewerPage
    if (attached != null && page != null) {
        InvoiceViewer(
            pages = attached.pages,
            initialPage = page,
            onShareClick = onShareClick,
            onDismiss = { viewerPage = null }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(Res.string.invoice_delete)) },
            text = { Text(stringResource(Res.string.invoice_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteInvoice()
                }) { Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(Res.string.cancel)) }
            }
        )
    }
}

@Composable
private fun DetailHeader(bikeName: String, title: String, onBackClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.HeaderHeight)
    ) {
        Box(Modifier.fillMaxSize().background(Gradients.getHeaderDone()))
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.8f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.Space2xl)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(Dimens.BackButtonSize)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.back),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = bikeName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(Dimens.RadiusLg))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(Dimens.RadiusLg))
            .padding(horizontal = 14.dp, vertical = Dimens.SpaceLg)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InvoiceSectionTitle(
    showActions: Boolean,
    onScanClick: () -> Unit,
    onImportClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().height(40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Receipt, contentDescription = null, tint = AccentTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Dimens.SpaceMd))
        Text(
            stringResource(Res.string.invoice),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (showActions) {
            Box {
                TextButton(onClick = { menuOpen = true }) {
                    Text(stringResource(Res.string.invoice_replace), color = AccentTeal, fontWeight = FontWeight.SemiBold)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.invoice_replace_scan)) },
                        leadingIcon = { Icon(Icons.Default.DocumentScanner, null) },
                        onClick = { menuOpen = false; onScanClick() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.invoice_replace_import)) },
                        leadingIcon = { Icon(Icons.Default.Image, null) },
                        onClick = { menuOpen = false; onImportClick() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.invoice_delete), color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuOpen = false; onDeleteClick() }
                    )
                }
            }
        }
    }
}

private val InvoiceCardHeight = 380.dp

@Composable
private fun InvoiceCardFrame(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.RadiusLg))
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(Dimens.RadiusLg)),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun InvoiceLoadingCard() {
    InvoiceCardFrame(Modifier.height(InvoiceCardHeight)) {
        CircularProgressIndicator(color = AccentTeal)
    }
}

@Composable
private fun EmptyInvoiceCard(onScanClick: () -> Unit, onImportClick: () -> Unit) {
    InvoiceCardFrame(borderColor = AccentTeal.copy(alpha = 0.35f)) {
        Column(
            modifier = Modifier.padding(Dimens.Space3xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .background(AccentTeal.copy(alpha = 0.15f), RoundedCornerShape(Dimens.RadiusLg)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Receipt, contentDescription = null, tint = AccentTeal, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(Dimens.SpaceXl))
            Text(
                stringResource(Res.string.invoice_none),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(Dimens.SpaceXs))
            Text(
                stringResource(Res.string.invoice_none_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(Dimens.Space2xl))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)) {
                InvoiceActionButton(
                    text = stringResource(Res.string.invoice_scan),
                    icon = Icons.Default.DocumentScanner,
                    tint = AccentTeal,
                    onClick = onScanClick,
                    modifier = Modifier.weight(1f)
                )
                InvoiceActionButton(
                    text = stringResource(Res.string.invoice_import),
                    icon = Icons.Default.Image,
                    tint = AccentBlue,
                    onClick = onImportClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InvoiceActionButton(
    text: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(Dimens.RadiusMd))
            .background(tint.copy(alpha = 0.1f))
            .border(1.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(Dimens.RadiusMd))
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.SpaceLg),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Dimens.SpaceMd))
        Text(text, color = tint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AttachedInvoiceCard(
    invoice: InvoiceState.Attached,
    isSaving: Boolean,
    onOpen: () -> Unit,
    onShareClick: () -> Unit
) {
    InvoiceCardFrame(
        Modifier
            .height(InvoiceCardHeight)
            .clickable(enabled = !isSaving, onClick = onOpen)
    ) {
        InvoicePageImage(
            bytes = invoice.pages.first(),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.SpaceXl)
        )

        if (invoice.pages.size > 1) {
            OverlayChip(
                text = stringResource(Res.string.invoice_pages, invoice.pages.size),
                modifier = Modifier.align(Alignment.BottomStart).padding(Dimens.SpaceLg)
            )
        }
        OverlayChip(
            text = stringResource(Res.string.invoice_share),
            icon = Icons.Default.Share,
            onClick = onShareClick,
            modifier = Modifier.align(Alignment.BottomEnd).padding(Dimens.SpaceLg)
        )

        if (isSaving) {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = AccentTeal) }
        }
    }
}

@Composable
internal fun OverlayChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.RadiusSm))
            .background(Color.Black.copy(alpha = 0.65f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

/** Decodes a JPEG page off the main thread (synchronously in previews and screenshot tests). */
@Composable
internal fun InvoicePageImage(
    bytes: ByteArray,
    contentScale: ContentScale,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberDecodedPage(bytes)
    Box(modifier, contentAlignment = Alignment.Center) {
        if (bitmap == null) {
            CircularProgressIndicator(color = AccentTeal, modifier = Modifier.size(32.dp))
        } else {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(Res.string.invoice),
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
