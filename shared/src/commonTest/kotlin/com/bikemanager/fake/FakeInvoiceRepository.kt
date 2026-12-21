package com.bikemanager.fake

import com.bikemanager.domain.model.ShareableFiles
import com.bikemanager.domain.common.AppError
import com.bikemanager.domain.common.Result
import com.bikemanager.domain.invoice.InvoiceRepository

class FakeInvoiceRepository : InvoiceRepository {
    val invoices = mutableMapOf<String, List<ByteArray>>()
    val sharedTitles = mutableListOf<String>()
    var shouldFail = false

    private fun failure() = Result.Failure(AppError.DatabaseError("Invoice storage failure"))

    override suspend fun getInvoicePages(maintenanceId: String): Result<List<ByteArray>> =
        if (shouldFail) failure() else Result.Success(invoices[maintenanceId].orEmpty())

    override suspend fun saveInvoice(maintenanceId: String, pages: List<ByteArray>): Result<Unit> {
        if (shouldFail) return failure()
        invoices[maintenanceId] = pages
        return Result.Success(Unit)
    }

    override suspend fun deleteInvoice(maintenanceId: String): Result<Unit> {
        if (shouldFail) return failure()
        invoices.remove(maintenanceId)
        return Result.Success(Unit)
    }

    override suspend fun deleteAllInvoices(): Result<Unit> {
        if (shouldFail) return failure()
        invoices.clear()
        return Result.Success(Unit)
    }

    override suspend fun prepareInvoiceForSharing(maintenanceId: String, title: String): Result<ShareableFiles> {
        val pages = invoices[maintenanceId]
        if (shouldFail || pages.isNullOrEmpty()) return failure()
        sharedTitles += title
        return Result.Success(ShareableFiles(pages.indices.map { "/cache/exports/invoice/${title}_$it.jpg" }, "image/jpeg"))
    }
}
