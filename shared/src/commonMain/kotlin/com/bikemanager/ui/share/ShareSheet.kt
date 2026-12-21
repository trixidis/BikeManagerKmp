package com.bikemanager.ui.share

import androidx.compose.runtime.Composable
import com.bikemanager.domain.model.ShareableFiles

/**
 * Opens the native share sheet (Android chooser, iOS UIActivityViewController).
 * Sharing is a UI action: the data layer only writes the files ([ShareableFiles]).
 */
fun interface ShareSheet {
    /**
     * @param title shown by the share sheet when the platform displays one (Android chooser title)
     * @throws Exception when the share sheet cannot be opened
     */
    fun share(files: ShareableFiles, title: String)
}

@Composable
expect fun rememberShareSheet(): ShareSheet
