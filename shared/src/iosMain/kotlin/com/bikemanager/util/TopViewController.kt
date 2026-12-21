package com.bikemanager.util

import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/**
 * The view controller currently on screen, to present system UI (scanner, share sheet…).
 * Lives in `util` because both the UI and the data layer present native iOS controllers.
 */
internal fun topViewController(): UIViewController? {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val window = scene?.windows?.firstOrNull { it is UIWindow } as? UIWindow
    var top = window?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}
