package com.bikemanager.domain.invoice

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.ShareableFiles

/**
 * Stores the scanned invoice attached to a maintenance.
 *
 * Invoices are kept on the device only (not synced with Firebase): one invoice per maintenance,
 * made of one or more JPEG pages, keyed by the maintenance id.
 */
interface InvoiceRepository {
    /** Returns the JPEG pages of the invoice, or an empty list when the maintenance has none. */
    suspend fun getInvoicePages(maintenanceId: String): Result<List<ByteArray>>

    /** Replaces the invoice of the maintenance with [pages] (JPEG bytes, in reading order). */
    suspend fun saveInvoice(maintenanceId: String, pages: List<ByteArray>): Result<Unit>

    /** Deletes the invoice of the maintenance. Succeeds when there is none. */
    suspend fun deleteInvoice(maintenanceId: String): Result<Unit>

    /** Deletes every invoice stored on the device (e.g. when the account is deleted). */
    suspend fun deleteAllInvoices(): Result<Unit>

    /**
     * Copies the invoice pages to files named after [title], for the UI to share (`image/jpeg`).
     * Fails when the maintenance has no invoice.
     */
    suspend fun prepareInvoiceForSharing(maintenanceId: String, title: String): Result<ShareableFiles>
}

/** Keeps only characters that are safe in a directory name (Firebase keys use [A-Za-z0-9_-]). */
internal fun String.toInvoiceDirName(): String = replace(Regex("[^A-Za-z0-9_-]"), "_")
