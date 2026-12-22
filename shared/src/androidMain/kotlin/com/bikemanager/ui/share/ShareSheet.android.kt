package com.bikemanager.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.bikemanager.domain.model.ShareableFiles
import java.io.File

/**
 * Files must be under cacheDir/exports: the only folder the app's FileProvider exposes
 * (androidApp res/xml/file_paths.xml).
 */
@Composable
actual fun rememberShareSheet(): ShareSheet {
    val context = LocalContext.current
    return remember(context) { ShareSheet { files, title -> context.share(files, title) } }
}

private fun Context.share(files: ShareableFiles, title: String) {
    val uris: List<Uri> = files.paths.map { path ->
        FileProvider.getUriForFile(this, "$packageName.fileprovider", File(path))
    }
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
    }.apply {
        type = files.mimeType
        // ClipData grants read access to every file to the app picked in the chooser
        clipData = ClipData.newUri(contentResolver, title, uris.first()).also { clip ->
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, title)
    // LocalContext is normally the Activity; NEW_TASK only if it is not
    if (this !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(chooser)
}
