package com.bikemanager.ui.maintenances

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bikemanager.ui.theme.AccentBlue
import com.bikemanager.ui.theme.AccentOrange
import com.bikemanager.ui.theme.AccentTeal
import com.bikemanager.ui.theme.BikeManagerTheme
import com.bikemanager.ui.theme.Dimens
import com.bikemanager.ui.theme.HeaderDoneEnd
import com.bikemanager.ui.theme.HeaderDoneMid
import com.bikemanager.ui.theme.HeaderDoneStart

/*
 * Planche de design : trois propositions pour joindre une facture scannée à un entretien.
 * Maquettes statiques uniquement (aucune logique), rendues par InvoiceDesignProposalsScreenshotTest.
 */

private val PhoneWidth = 340.dp
private val PhoneHeight = 720.dp

@Preview(name = "Factures - 3 propositions", widthDp = 1160, heightDp = 900)
@Composable
internal fun InvoiceDesignProposalsPreview() {
    BikeManagerTheme(darkTheme = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050506))
                .padding(28.dp)
        ) {
            Text(
                "Joindre une facture à un entretien",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Trois propositions — scan à la validation de l'entretien, consultation a posteriori",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Proposal(
                    "A",
                    "Trombone sur la carte",
                    "Scan proposé dans « Marquer comme fait ». Un badge trombone sur la carte ouvre la facture en plein écran."
                ) { ProposalA() }
                Proposal(
                    "B",
                    "Fiche détail d'entretien",
                    "Un tap sur un entretien fait ouvre sa fiche : infos, vignette de la facture, scanner / importer / remplacer."
                ) { ProposalB() }
                Proposal(
                    "C",
                    "Onglet « Factures »",
                    "Troisième onglet : galerie de toutes les factures de la moto, liées à leur entretien, avec FAB de scan."
                ) { ProposalC() }
            }
        }
    }
}

@Composable
private fun Proposal(letter: String, title: String, desc: String, phone: @Composable () -> Unit) {
    Column(modifier = Modifier.width(PhoneWidth)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).background(AccentOrange, CircleShape),
                contentAlignment = Alignment.Center
            ) { Text(letter, color = Color.White, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            desc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.height(36.dp)
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(PhoneWidth, PhoneHeight)
                .clip(RoundedCornerShape(32.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(2.dp, Color(0xFF2A2A30), RoundedCornerShape(32.dp))
        ) { phone() }
    }
}

// ---------------------------------------------------------------- Shared bits

@Composable
private fun MiniHeader(title: String, height: Dp = 130.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.linearGradient(listOf(HeaderDoneStart, HeaderDoneMid, HeaderDoneEnd)))
            .padding(16.dp)
    ) {
        Box(
            Modifier.size(36.dp).background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        Column(Modifier.align(Alignment.BottomStart)) {
            Text("Yamaha MT-07", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
            Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MiniTabs(labels: List<String>, selected: Int) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        labels.forEachIndexed { i, label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .background(
                        if (i == selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                        RoundedCornerShape(9.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (i == selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DoneCard(name: String, value: String, date: String, trailing: @Composable () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        shape = RoundedCornerShape(Dimens.RadiusLg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(40.dp).background(AccentBlue.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Build, null, tint = AccentBlue, modifier = Modifier.size(18.dp)) }
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(AccentOrange, CircleShape))
                    Spacer(Modifier.width(4.dp))
                    Text(value, style = MaterialTheme.typography.labelSmall, color = AccentOrange, fontWeight = FontWeight.SemiBold)
                    Text(
                        "  •  $date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            trailing()
        }
    }
}

/** Fake scanned receipt drawn with boxes. */
@Composable
private fun InvoicePaper(modifier: Modifier = Modifier, dense: Boolean = false) {
    val line = Color(0xFFBFC3C9)
    Column(
        modifier = modifier
            .background(Color(0xFFF7F5EF), RoundedCornerShape(6.dp))
            .padding(if (dense) 6.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (dense) 3.dp else 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(if (dense) 10.dp else 22.dp).background(AccentOrange, RoundedCornerShape(3.dp)))
            Spacer(Modifier.width(if (dense) 4.dp else 8.dp))
            if (dense) {
                Box(Modifier.fillMaxWidth(0.6f).height(4.dp).background(Color(0xFF444444)))
            } else {
                Text("MOTO SERVICE 38", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
            }
        }
        if (!dense) {
            Text("FACTURE N° 2026-1142 — 14/11/2026", fontSize = 9.sp, color = Color(0xFF555555))
        }
        val widths = if (dense) listOf(0.9f, 0.7f, 0.8f, 0.5f) else listOf(0.95f, 0.8f, 0.9f, 0.6f, 0.85f, 0.7f)
        widths.forEach { w ->
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth(w * 0.7f).height(if (dense) 3.dp else 5.dp).background(line))
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(if (dense) 8.dp else 26.dp).height(if (dense) 3.dp else 5.dp).background(line))
            }
        }
        Spacer(Modifier.height(if (dense) 2.dp else 6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (dense) {
                Box(Modifier.width(14.dp).height(4.dp).background(Color(0xFF444444)))
            } else {
                Text("TOTAL TTC", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
            }
            Spacer(Modifier.weight(1f))
            if (dense) {
                Box(Modifier.width(12.dp).height(4.dp).background(Color(0xFF444444)))
            } else {
                Text("186,40 €", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
            }
        }
    }
}

@Composable
private fun SheetSurface(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(topStart = Dimens.Radius2xl, topEnd = Dimens.Radius2xl)
            )
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 22.dp)
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .width(36.dp)
                .height(4.dp)
                .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun PrimaryButton(text: String, icon: ImageVector? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(Brush.horizontalGradient(listOf(AccentOrange, Color(0xFFE55A2B))), RoundedCornerShape(12.dp)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun OutlineAction(text: String, icon: ImageVector, modifier: Modifier = Modifier, tint: Color = AccentTeal) {
    Row(
        modifier = modifier
            .height(44.dp)
            .border(1.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = tint, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FakeField(label: String, value: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Scrim() = Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))

// ---------------------------------------------------------------- Proposal A

@Composable
private fun ProposalA() {
    Box(Modifier.fillMaxSize()) {
        Column {
            MiniHeader("Entretiens")
            MiniTabs(listOf("Faits · 3", "À faire · 2"), 0)
            DoneCard("Vidange + filtre", "12 500 km", "14/11/2026") { PaperclipBadge() }
            DoneCard("Pneu arrière", "11 200 km", "02/09/2026")
            DoneCard("Kit chaîne", "9 800 km", "18/05/2026") { PaperclipBadge() }
        }
        Scrim()
        // "Mark as done" sheet with scan step
        Column(Modifier.align(Alignment.BottomCenter)) {
            SheetSurface {
                Text("Marquer comme fait", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text("Révision 15 000 km", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                FakeField("Nombre de km", "15 020")
                Spacer(Modifier.height(12.dp))
                Text("Facture (optionnel)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, AccentTeal.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InvoicePaper(Modifier.size(44.dp, 58.dp), dense = true)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("facture_moto_service.pdf", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("1 page · scannée", style = MaterialTheme.typography.labelSmall, color = AccentTeal)
                    }
                    Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Valider")
            }
        }
    }
}

@Composable
private fun PaperclipBadge() {
    Box(
        Modifier.size(32.dp).background(AccentTeal.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Default.AttachFile, "Facture", tint = AccentTeal, modifier = Modifier.size(16.dp)) }
}

// ---------------------------------------------------------------- Proposal B

@Composable
private fun ProposalB() {
    Column(Modifier.fillMaxSize()) {
        MiniHeader("Vidange + filtre", height = 150.dp)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Kilométrage", "12 500 km", AccentOrange, Modifier.weight(1f))
                StatTile("Date", "14/11/2026", AccentBlue, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Receipt, null, tint = AccentTeal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Facture", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.weight(1f))
                Text("Remplacer", style = MaterialTheme.typography.labelMedium, color = AccentTeal)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                InvoicePaper(Modifier.fillMaxHeight().aspectRatio(0.72f))
                Row(
                    Modifier.align(Alignment.BottomEnd).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Partager", color = Color.White, fontSize = 10.sp)
                }
            }
            Text(
                "Sans facture, cette zone devient :",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineAction("Scanner", Icons.Default.DocumentScanner, Modifier.weight(1f))
                OutlineAction("Importer", Icons.Default.Image, Modifier.weight(1f), tint = AccentBlue)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- Proposal C

@Composable
private fun ProposalC() {
    Box(Modifier.fillMaxSize()) {
        Column {
            MiniHeader("Entretiens")
            MiniTabs(listOf("Faits", "À faire", "Factures · 4"), 2)
            Text(
                "2026",
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InvoiceTile("Vidange + filtre", "14/11 · 186 €", Modifier.weight(1f))
                    InvoiceTile("Pneu arrière", "02/09 · 142 €", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InvoiceTile("Kit chaîne", "18/05 · 229 €", Modifier.weight(1f))
                    InvoiceTile("Plaquettes AV", "03/03 · 64 €", Modifier.weight(1f))
                }
            }
        }
        // Scan FAB
        Row(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-18).dp, y = (-22).dp)
                .height(54.dp)
                .background(Brush.linearGradient(listOf(AccentOrange, Color(0xFFE55A2B))), RoundedCornerShape(18.dp))
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Scanner", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InvoiceTile(title: String, meta: String, modifier: Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        Box {
            InvoicePaper(Modifier.fillMaxWidth().height(120.dp))
            Box(
                Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).background(AccentBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Start)
    }
}

