package com.bikemanager.domain.model

/**
 * Files written on the device, ready to be handed to the native share sheet by the UI.
 *
 * @param paths absolute paths, in the order they should be shared (never empty)
 * @param mimeType MIME type shared by every file (e.g. `application/pdf`, `image/jpeg`)
 */
data class ShareableFiles(
    val paths: List<String>,
    val mimeType: String,
) {
    init {
        require(paths.isNotEmpty()) { "Nothing to share" }
    }
}
