package com.bikemanager.ui.maintenancedetail

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshot tests of the maintenance detail (invoice) previews.
 *
 * Record:  ./gradlew :shared:recordRoborazziDebug
 * Verify:  ./gradlew :shared:verifyRoborazziDebug
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class MaintenanceDetailScreenScreenshotTest {

    @Test
    fun withInvoiceDark() = captureRoboImage("screenshots/maintenance_detail_invoice_dark.png") {
        MaintenanceDetailWithInvoiceDarkPreview()
    }

    @Test
    fun withInvoiceLight() = captureRoboImage("screenshots/maintenance_detail_invoice_light.png") {
        MaintenanceDetailWithInvoiceLightPreview()
    }

    @Test
    fun emptyDark() = captureRoboImage("screenshots/maintenance_detail_empty_dark.png") {
        MaintenanceDetailEmptyDarkPreview()
    }

    @Test
    fun emptyLight() = captureRoboImage("screenshots/maintenance_detail_empty_light.png") {
        MaintenanceDetailEmptyLightPreview()
    }

    @Test
    fun viewer() = captureRoboImage("screenshots/invoice_viewer.png") {
        InvoiceViewerPreview()
    }
}
