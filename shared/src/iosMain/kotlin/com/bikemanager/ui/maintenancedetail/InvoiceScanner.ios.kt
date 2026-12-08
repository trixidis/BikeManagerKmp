package com.bikemanager.ui.maintenancedetail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.bikemanager.util.toByteArray
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.VisionKit.VNDocumentCameraScan
import platform.VisionKit.VNDocumentCameraViewController
import platform.VisionKit.VNDocumentCameraViewControllerDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.max
import kotlin.math.min

@Composable
actual fun rememberInvoiceScanner(
    onPagesCaptured: (List<ByteArray>) -> Unit,
    onError: (Throwable) -> Unit
): InvoiceScanner {
    val currentOnPages by rememberUpdatedState(onPagesCaptured)
    val currentOnError by rememberUpdatedState(onError)
    return remember {
        IosInvoiceScanner(
            onPagesCaptured = { currentOnPages(it) },
            onError = { currentOnError(it) }
        )
    }
}

private class IosInvoiceScanner(
    private val onPagesCaptured: (List<ByteArray>) -> Unit,
    private val onError: (Throwable) -> Unit
) : InvoiceScanner {

    // UIKit only keeps weak references to delegates: hold them while their controller is shown
    private var scanDelegate: NSObject? = null
    private var pickerDelegate: NSObject? = null

    override fun scan() {
        if (!VNDocumentCameraViewController.isSupported()) {
            onError(IllegalStateException("Document scanner not supported on this device"))
            return
        }
        val presenter = topViewController() ?: return onError(IllegalStateException("No view controller"))
        val controller = VNDocumentCameraViewController()
        val delegate = ScanDelegate { pages, error ->
            scanDelegate = null
            when {
                error != null -> onError(IllegalStateException(error.localizedDescription))
                !pages.isNullOrEmpty() -> onPagesCaptured(pages)
            }
        }
        scanDelegate = delegate
        controller.delegate = delegate
        presenter.presentViewController(controller, animated = true, completion = null)
    }

    override fun importFromGallery() {
        val presenter = topViewController() ?: return onError(IllegalStateException("No view controller"))
        val configuration = PHPickerConfiguration().apply {
            filter = PHPickerFilter.imagesFilter
            selectionLimit = INVOICE_MAX_GALLERY_PAGES.toLong()
        }
        val controller = PHPickerViewController(configuration)
        val delegate = PickerDelegate { pages ->
            pickerDelegate = null
            if (pages.isNotEmpty()) onPagesCaptured(pages)
        }
        pickerDelegate = delegate
        controller.delegate = delegate
        presenter.presentViewController(controller, animated = true, completion = null)
    }
}

private class ScanDelegate(
    private val onDone: (pages: List<ByteArray>?, error: NSError?) -> Unit
) : NSObject(), VNDocumentCameraViewControllerDelegateProtocol {

    override fun documentCameraViewController(
        controller: VNDocumentCameraViewController,
        didFinishWithScan: VNDocumentCameraScan
    ) {
        val pages = (0uL until didFinishWithScan.pageCount).mapNotNull { index ->
            didFinishWithScan.imageOfPageAtIndex(index).toNormalizedJpeg()
        }
        controller.dismissViewControllerAnimated(true) { onDone(pages, null) }
    }

    override fun documentCameraViewControllerDidCancel(controller: VNDocumentCameraViewController) {
        controller.dismissViewControllerAnimated(true) { onDone(null, null) }
    }

    override fun documentCameraViewController(
        controller: VNDocumentCameraViewController,
        didFailWithError: NSError
    ) {
        controller.dismissViewControllerAnimated(true) { onDone(null, didFailWithError) }
    }
}

private class PickerDelegate(
    private val onDone: (List<ByteArray>) -> Unit
) : NSObject(), PHPickerViewControllerDelegateProtocol {

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val results = didFinishPicking.filterIsInstance<PHPickerResult>()
        if (results.isEmpty()) {
            onDone(emptyList())
            return
        }
        // Items load asynchronously on background queues: collect them on the main queue, keeping the picked order
        val pages = arrayOfNulls<ByteArray>(results.size)
        var remaining = results.size
        results.forEachIndexed { index, result ->
            result.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { data: NSData?, _: NSError? ->
                val jpeg = data?.let { UIImage(data = it) }?.toNormalizedJpeg()
                dispatch_async(dispatch_get_main_queue()) {
                    pages[index] = jpeg
                    remaining--
                    if (remaining == 0) onDone(pages.filterNotNull())
                }
            }
        }
    }
}

/** Redraws the image (applies its orientation), downscales it and encodes it as JPEG. */
@OptIn(ExperimentalForeignApi::class)
private fun UIImage.toNormalizedJpeg(): ByteArray? {
    val (width, height) = size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return null
    val ratio = min(1.0, INVOICE_PAGE_MAX_SIDE / max(width, height))
    val targetWidth = width * ratio
    val targetHeight = height * ratio
    val format = UIGraphicsImageRendererFormat.defaultFormat().apply { scale = 1.0 }
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetWidth, targetHeight), format = format)
    val image = renderer.imageWithActions { _ ->
        this@toNormalizedJpeg.drawInRect(CGRectMake(0.0, 0.0, targetWidth, targetHeight))
    }
    return UIImageJPEGRepresentation(image, 0.85)?.toByteArray()
}

/** The view controller currently on screen, to present system UI from Compose. */
internal fun topViewController(): UIViewController? {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val window = scene?.windows?.firstOrNull { it is UIWindow } as? UIWindow
    var top = window?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}
