package com.bikemanager.data.invoice

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.bikemanager.domain.common.AppError
import com.bikemanager.data.error.ErrorHandler
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository
import com.bikemanager.domain.invoice.toInvoiceDirName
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

    override suspend fun shareInvoice(maintenanceId: String, title: String): Result<Unit> =
        io("sharing invoice") {
            val pages = invoiceDir(maintenanceId).pageFiles()
            check(pages.isNotEmpty()) { "No invoice to share" }

            // FileProvider only exposes cacheDir/exports (see androidApp res/xml/file_paths.xml)
            val shareDir = File(context.cacheDir, "exports/invoice").apply { deleteRecursively(); mkdirs() }
            val baseName = "facture_${title.toInvoiceDirName()}"
            val uris: List<Uri> = pages.mapIndexed { index, page ->
                val name = if (pages.size == 1) "$baseName.jpg" else "${baseName}_${index + 1}.jpg"
                val copy = page.copyTo(File(shareDir, name), overwrite = true)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
            }

            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }.apply {
                type = "image/jpeg"
                clipData = ClipData.newUri(context.contentResolver, title, uris.first()).also { clip ->
                    uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) { context.startActivity(chooser) }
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
