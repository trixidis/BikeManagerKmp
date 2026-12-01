package com.bikemanager.ui.maintenancedetail

import androidx.compose.runtime.Composable

/**
 * Captures invoice pages with the platform tools:
 * - Android: ML Kit document scanner (edge detection, crop, multi-page) and the photo picker
 * - iOS: VisionKit document camera and PHPicker
 *
 * Pages are delivered as JPEG bytes, downscaled and with orientation applied.
 */
interface InvoiceScanner {
    /** Opens the document scanner (camera). */
    fun scan()

    /** Lets the user pick one or more existing photos. */
    fun importFromGallery()
}

/**
 * @param onPagesCaptured called on the main thread with the captured pages (never empty).
 *   Not called when the user cancels.
 * @param onError called when the scanner cannot be opened or the pages cannot be read.
 */
@Composable
expect fun rememberInvoiceScanner(
    onPagesCaptured: (List<ByteArray>) -> Unit,
    onError: (Throwable) -> Unit
): InvoiceScanner

/** Longest side, in pixels, of a stored page: keeps text readable while limiting file size. */
internal const val INVOICE_PAGE_MAX_SIDE = 2400

/** Maximum number of photos picked at once from the gallery. */
internal const val INVOICE_MAX_GALLERY_PAGES = 10
