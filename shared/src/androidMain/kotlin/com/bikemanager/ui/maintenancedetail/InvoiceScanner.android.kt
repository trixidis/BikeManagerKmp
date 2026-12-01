package com.bikemanager.ui.maintenancedetail

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
actual fun rememberInvoiceScanner(
    onPagesCaptured: (List<ByteArray>) -> Unit,
    onError: (Throwable) -> Unit
): InvoiceScanner {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPages by rememberUpdatedState(onPagesCaptured)
    val currentOnError by rememberUpdatedState(onError)

    fun readPages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            try {
                val pages = withContext(Dispatchers.IO) { uris.map { context.readAsJpeg(it) } }
                currentOnPages(pages)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                currentOnError(e)
            }
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scan = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            readPages(scan?.pages?.map { it.imageUri }.orEmpty())
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = INVOICE_MAX_GALLERY_PAGES)
    ) { uris -> readPages(uris) }

    return remember(context) {
        object : InvoiceScanner {
            override fun scan() {
                val activity = context.findActivity()
                if (activity == null) {
                    currentOnError(IllegalStateException("No activity to launch the scanner"))
                    return
                }
                val options = GmsDocumentScannerOptions.Builder()
                    .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                    .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                    .setGalleryImportAllowed(true)
                    .build()
                GmsDocumentScanning.getClient(options)
                    .getStartScanIntent(activity)
                    .addOnSuccessListener { sender ->
                        scanLauncher.launch(IntentSenderRequest.Builder(sender).build())
                    }
                    .addOnFailureListener { currentOnError(it) }
            }

            override fun importFromGallery() {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Decodes [uri] (applying EXIF orientation on API 28+), downscales it and re-encodes it as JPEG. */
private fun Context.readAsJpeg(uri: Uri): ByteArray {
    val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
            val longest = max(info.size.width, info.size.height)
            if (longest > INVOICE_PAGE_MAX_SIDE) {
                val ratio = INVOICE_PAGE_MAX_SIDE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * ratio).roundToInt(),
                    (info.size.height * ratio).roundToInt()
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= INVOICE_PAGE_MAX_SIDE) sampleSize *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Unreadable image")
    }
    return ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bitmap.recycle()
        out.toByteArray()
    }
}
