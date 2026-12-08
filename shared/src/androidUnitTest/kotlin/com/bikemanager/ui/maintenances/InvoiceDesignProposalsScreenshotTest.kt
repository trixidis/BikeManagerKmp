package com.bikemanager.ui.maintenances

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Design board: three proposals for attaching a scanned invoice to a maintenance.
 * Record: ./gradlew :shared:recordRoborazziDebug
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1160dp-h900dp-xhdpi")
class InvoiceDesignProposalsScreenshotTest {

    @Test
    fun invoiceDesignProposals() {
        captureRoboImage(filePath = "screenshots/invoice_design_proposals.png") {
            InvoiceDesignProposalsPreview()
        }
    }
}
