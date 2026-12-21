package com.bikemanager.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bikemanager.domain.model.ShareableFiles
import com.bikemanager.util.topViewController
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberShareSheet(): ShareSheet = remember {
    ShareSheet { files, _ -> present(files) }
}

/** iOS shows the file names, not a title. */
private fun present(files: ShareableFiles) {
    val presenter = topViewController() ?: error("No view controller to present from")
    val urls = files.paths.map { NSURL.fileURLWithPath(it) }
    val controller = UIActivityViewController(activityItems = urls, applicationActivities = null)
    if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) {
        controller.popoverPresentationController?.sourceView = presenter.view
    }
    presenter.presentViewController(controller, animated = true, completion = null)
}
