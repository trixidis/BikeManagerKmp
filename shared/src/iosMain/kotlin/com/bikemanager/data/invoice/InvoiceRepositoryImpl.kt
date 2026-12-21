package com.bikemanager.data.invoice

import com.bikemanager.domain.common.AppError
import com.bikemanager.data.error.ErrorHandler
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.invoice.toInvoiceDirName
import com.bikemanager.util.topViewController
import com.bikemanager.util.toByteArray
import com.bikemanager.util.toNSData
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.popoverPresentationController

/**
 * iOS implementation: pages are stored as JPEG files in
 * `Documents/invoices/{maintenanceId}/page_000.jpg`, `page_001.jpg`, ...
 * (Documents is included in the device backup.)
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class InvoiceRepositoryImpl(
    private val errorHandler: ErrorHandler,
) : InvoiceRepository {

    private val fileManager get() = NSFileManager.defaultManager

    private val rootDir: String by lazy {
        val documents = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
            .first() as String
        "$documents/invoices"
    }

    private fun invoiceDir(maintenanceId: String) = "$rootDir/${maintenanceId.toInvoiceDirName()}"

    private fun pagePaths(dir: String): List<String> {
        val names = fileManager.contentsOfDirectoryAtPath(dir, null)?.filterIsInstance<String>().orEmpty()
        return names.filter { it.startsWith("page_") }.sorted().map { "$dir/$it" }
    }

    override suspend fun getInvoicePages(maintenanceId: String): Result<List<ByteArray>> =
        io("loading invoice") {
            pagePaths(invoiceDir(maintenanceId)).mapNotNull { NSData.dataWithContentsOfFile(it)?.toByteArray() }
        }

    override suspend fun saveInvoice(maintenanceId: String, pages: List<ByteArray>): Result<Unit> {
        if (pages.isEmpty()) {
            return Result.Failure(AppError.ValidationError("Invoice has no page", "pages"))
        }
        return io("saving invoice") {
            val target = invoiceDir(maintenanceId)
            val tmp = "$target.tmp"
            fileManager.removeItemAtPath(tmp, null)
            check(fileManager.createDirectoryAtPath(tmp, true, null, null)) { "Could not create invoice directory" }
            pages.forEachIndexed { index, bytes ->
                check(bytes.toNSData().writeToFile("$tmp/${pageName(index)}", true)) { "Could not write invoice page" }
            }
            fileManager.removeItemAtPath(target, null)
            check(fileManager.moveItemAtPath(tmp, target, null)) { "Could not move invoice into place" }
        }
    }

    override suspend fun deleteInvoice(maintenanceId: String): Result<Unit> =
        io("deleting invoice") {
            val dir = invoiceDir(maintenanceId)
            if (fileManager.fileExistsAtPath(dir)) fileManager.removeItemAtPath(dir, null)
            Unit
        }

    override suspend fun deleteAllInvoices(): Result<Unit> =
        io("deleting all invoices") {
            if (fileManager.fileExistsAtPath(rootDir)) fileManager.removeItemAtPath(rootDir, null)
            Unit
        }

    override suspend fun shareInvoice(maintenanceId: String, title: String): Result<Unit> =
        io("sharing invoice") {
            val pages = pagePaths(invoiceDir(maintenanceId))
            check(pages.isNotEmpty()) { "No invoice to share" }

            // Copy with a readable name: the share sheet shows the file name
            val shareDir = NSTemporaryDirectory() + "invoice_share"
            fileManager.removeItemAtPath(shareDir, null)
            fileManager.createDirectoryAtPath(shareDir, true, null, null)
            val baseName = "facture_${title.toInvoiceDirName()}"
            val urls = pages.mapIndexed { index, path ->
                val name = if (pages.size == 1) "$baseName.jpg" else "${baseName}_${index + 1}.jpg"
                val dest = "$shareDir/$name"
                fileManager.copyItemAtPath(path, dest, null)
                NSURL.fileURLWithPath(dest)
            }

            withContext(Dispatchers.Main) {
                val presenter = topViewController() ?: error("No view controller to present from")
                val controller = UIActivityViewController(activityItems = urls, applicationActivities = null)
                if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) {
                    controller.popoverPresentationController?.sourceView = presenter.view
                }
                presenter.presentViewController(controller, animated = true, completion = null)
            }
        }

    private suspend fun <T> io(operation: String, block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.Failure(errorHandler.handle(e, operation))
            }
        }

    private fun pageName(index: Int) = "page_${index.toString().padStart(3, '0')}.jpg"
}
