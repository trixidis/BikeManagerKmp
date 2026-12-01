package com.bikemanager.ui.maintenancedetail

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import com.bikemanager.presentation.maintenancedetail.InvoiceState
import com.bikemanager.ui.theme.BikeManagerTheme
import java.io.ByteArrayOutputStream

/** Draws a fake workshop invoice and encodes it as JPEG, like a scanned page. */
internal fun previewInvoicePage(number: Int = 1): ByteArray {
    val width = 840
    val height = 1188
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFFF8F6F0.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = 0xFFFF6B35.toInt()
    canvas.drawRect(60f, 60f, 130f, 130f, paint)
    paint.color = 0xFF222222.toInt()
    paint.typeface = Typeface.DEFAULT_BOLD
    paint.textSize = 44f
    canvas.drawText("MOTO SERVICE 38", 160f, 112f, paint)
    paint.typeface = Typeface.DEFAULT
    paint.textSize = 26f
    canvas.drawText("Facture n° 2026-1142 — 14/11/2026 — page $number", 60f, 200f, paint)
    canvas.drawText("Yamaha MT-07 — 12 500 km", 60f, 240f, paint)

    val rows = listOf(
        "Huile moteur 10W40 (3 L)" to "48,90 €",
        "Filtre à huile" to "14,50 €",
        "Joint de vidange" to "2,10 €",
        "Contrôle chaîne + graissage" to "15,00 €",
        "Main d'œuvre (1 h)" to "70,00 €",
        "Petites fournitures" to "5,90 €",
    )
    var y = 340f
    paint.textSize = 28f
    rows.forEach { (label, price) ->
        canvas.drawText(label, 60f, y, paint)
        canvas.drawText(price, width - 60f - paint.measureText(price), y, paint)
        paint.color = 0xFFDDDDDD.toInt()
        canvas.drawRect(60f, y + 18f, width - 60f, y + 20f, paint)
        paint.color = 0xFF222222.toInt()
        y += 72f
    }
    paint.typeface = Typeface.DEFAULT_BOLD
    paint.textSize = 34f
    canvas.drawText("TOTAL TTC", 60f, y + 60f, paint)
    val total = "186,40 €"
    canvas.drawText(total, width - 60f - paint.measureText(total), y + 60f, paint)

    return ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        out.toByteArray()
    }
}

@Composable
private fun DetailPreview(darkTheme: Boolean, invoice: InvoiceState, isSaving: Boolean = false) {
    // Inspection mode: invoice pages are decoded synchronously so they show up in screenshots
    CompositionLocalProvider(LocalInspectionMode provides true) {
        BikeManagerTheme(darkTheme = darkTheme) {
            MaintenanceDetailScreen(
                bikeName = "Yamaha MT-07",
                maintenanceName = "Vidange + filtre à huile",
                valueText = "12 500 km",
                dateText = "14/11/2026",
                invoice = invoice,
                isSaving = isSaving,
                snackbarHostState = remember { SnackbarHostState() },
                onBackClick = {},
                onScanClick = {},
                onImportClick = {},
                onShareClick = {},
                onDeleteInvoice = {}
            )
        }
    }
}

@Preview(name = "Detail - invoice - Dark", widthDp = 411, heightDp = 891)
@Composable
internal fun MaintenanceDetailWithInvoiceDarkPreview() =
    DetailPreview(darkTheme = true, invoice = InvoiceState.Attached(listOf(previewInvoicePage(1), previewInvoicePage(2))))

@Preview(name = "Detail - invoice - Light", widthDp = 411, heightDp = 891)
@Composable
internal fun MaintenanceDetailWithInvoiceLightPreview() =
    DetailPreview(darkTheme = false, invoice = InvoiceState.Attached(listOf(previewInvoicePage(1))))

@Preview(name = "Detail - no invoice - Dark", widthDp = 411, heightDp = 891)
@Composable
internal fun MaintenanceDetailEmptyDarkPreview() = DetailPreview(darkTheme = true, invoice = InvoiceState.None)

@Preview(name = "Detail - no invoice - Light", widthDp = 411, heightDp = 891)
@Composable
internal fun MaintenanceDetailEmptyLightPreview() = DetailPreview(darkTheme = false, invoice = InvoiceState.None)

@Preview(name = "Invoice viewer", widthDp = 411, heightDp = 891)
@Composable
internal fun InvoiceViewerPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        BikeManagerTheme(darkTheme = true) {
            InvoiceViewerContent(
                pages = listOf(previewInvoicePage(1), previewInvoicePage(2)),
                initialPage = 0,
                onShareClick = {},
                onDismiss = {}
            )
        }
    }
}
