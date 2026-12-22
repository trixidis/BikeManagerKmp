package com.bikemanager.data.invoice

import android.content.Context
import com.bikemanager.domain.common.AppError
import com.bikemanager.data.error.ErrorHandler
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.invoice.toInvoiceDirName
import com.bikemanager.domain.model.ShareableFiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Android implementation: pages are stored as JPEG files in
 * `filesDir/invoices/{maintenanceId}/page_000.jpg`, `page_001.jpg`, ...
 */
class InvoiceRepositoryImpl(
    private val context: Context,
    private val errorHandler: ErrorHandler,
) : InvoiceRepository {

    private val rootDir: File get() = File(context.filesDir, "invoices")

    private fun invoiceDir(maintenanceId: String) = File(rootDir, maintenanceId.toInvoiceDirName())

    private fun File.pageFiles(): List<File> =
        listFiles { f -> f.isFile && f.name.startsWith("page_") }?.sortedBy { it.name }.orEmpty()

    override suspend fun getInvoicePages(maintenanceId: String): Result<List<ByteArray>> =
        io("loading invoice") { invoiceDir(maintenanceId).pageFiles().map { it.readBytes() } }

    override suspend fun saveInvoice(maintenanceId: String, pages: List<ByteArray>): Result<Unit> {
        if (pages.isEmpty()) {
            return Result.Failure(AppError.ValidationError("Invoice has no page", "pages"))
        }
        return io("saving invoice") {
            val target = invoiceDir(maintenanceId)
            // Write into a temporary directory first so a failure never leaves a half-written invoice
            val tmp = File(rootDir, "${target.name}.tmp").apply { deleteRecursively(); mkdirs() }
            pages.forEachIndexed { index, bytes -> File(tmp, pageName(index)).writeBytes(bytes) }
            target.deleteRecursively()
            if (!tmp.renameTo(target)) {
                tmp.deleteRecursively()
                throw IllegalStateException("Could not move invoice into place")
            }
        }
    }

    override suspend fun deleteInvoice(maintenanceId: String): Result<Unit> =
        io("deleting invoice") { invoiceDir(maintenanceId).deleteRecursively(); Unit }

    override suspend fun deleteAllInvoices(): Result<Unit> =
        io("deleting all invoices") { rootDir.deleteRecursively(); Unit }

    override suspend fun prepareInvoiceForSharing(maintenanceId: String, title: String): Result<ShareableFiles> =
        io("preparing invoice for sharing") {
            val pages = invoiceDir(maintenanceId).pageFiles()
            check(pages.isNotEmpty()) { "No invoice to share" }

            // Copied under cacheDir/exports, the only folder the app's FileProvider exposes
            // (androidApp res/xml/file_paths.xml), with a readable name: the share sheet shows it
            val shareDir = File(context.cacheDir, "exports/invoice").apply { deleteRecursively(); mkdirs() }
            val baseName = "facture_${title.toInvoiceDirName()}"
            val copies = pages.mapIndexed { index, page ->
                val name = if (pages.size == 1) "$baseName.jpg" else "${baseName}_${index + 1}.jpg"
                page.copyTo(File(shareDir, name), overwrite = true).absolutePath
            }
            ShareableFiles(paths = copies, mimeType = "image/jpeg")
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
