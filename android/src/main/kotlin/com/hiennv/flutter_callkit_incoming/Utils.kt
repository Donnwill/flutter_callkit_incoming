package com.hiennv.flutter_callkit_incoming

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import com.fasterxml.jackson.databind.ObjectMapper
import java.lang.ref.WeakReference


class Utils {

    companion object {

        private var mapper: ObjectMapper? = null


        fun getGsonInstance(): ObjectMapper {
            if (mapper == null) {
                mapper = ObjectMapper()
            }
            return mapper!!
        }

        @JvmStatic
        fun dpToPx(dp: Float): Float {
            return dp * Resources.getSystem().displayMetrics.density
        }

        @JvmStatic
        fun pxToDp(px: Float): Float {
            return px / Resources.getSystem().displayMetrics.density
        }

        @JvmStatic
        fun getScreenWidth(): Int {
            return Resources.getSystem().displayMetrics.widthPixels
        }

        @JvmStatic
        fun getScreenHeight(): Int {
            return Resources.getSystem().displayMetrics.heightPixels
        }

        fun getNavigationBarHeight(context: Context): Int {
            val resources = context.resources
            val id = resources.getIdentifier(
                    "navigation_bar_height", "dimen", "android"
            )
            return if (id > 0) {
                resources.getDimensionPixelSize(id)
            } else 0
        }

        fun getStatusBarHeight(context: Context): Int {
            val resources = context.resources
            val id: Int =
                    resources.getIdentifier("status_bar_height", "dimen", "android")
            return if (id > 0) {
                resources.getDimensionPixelSize(id)
            } else 0
        }

        fun backToForeground(context: Context) {
            val packageName = context.packageName
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.cloneFilter()
            intent?.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            intent?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(intent)
        }

        fun <T, C : MutableCollection<WeakReference<T>>> C.reapCollection(): C {
            this.removeAll {
                it.get() == null
            }
            return this
        }

        fun isTablet(context: Context): Boolean {
            return context.resources.getBoolean(R.bool.isTablet)
        }
    }
}

/**
 * HEARTSPAGES: where an avatar path is allowed to point.
 *
 * Upstream assumes anything that is not http(s) names an asset bundled in the
 * APK and rewrites it into `file:///android_asset/flutter_assets/`. Our
 * picture is end to end encrypted, so it is decrypted on the phone and written
 * to the app's own files: the path handed over is already a real file, and
 * prefixing it looked for the whole disk path inside the APK and found
 * nothing.
 *
 * Lives here because two places load that avatar, the notification and the
 * full screen activity, and fixing only the first is exactly how the call
 * notification got the partner's face while the lock screen kept a grey
 * silhouette.
 */
internal fun resolveHeartsPagesAvatar(avatarUrl: String): String {
    if (avatarUrl.startsWith("http://", true) || avatarUrl.startsWith("https://", true)) return avatarUrl
    if (avatarUrl.startsWith("file://", true)) return avatarUrl
    if (avatarUrl.startsWith("/")) return "file://$avatarUrl"

    return String.format("file:///android_asset/flutter_assets/%s", avatarUrl)
}
