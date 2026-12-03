package com.hiennv.flutter_callkit_incoming

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * HEARTSPAGES: what an avatar path is allowed to point at.
 *
 * The bug this guards against was silent. Upstream assumed anything that is
 * not http(s) names an asset bundled in the Flutter build, so an absolute path
 * to a real file on disk was rewritten into an asset URL, looked for inside
 * the APK, and not found. The notification simply fell back to a letter, which
 * reads as "no picture set" rather than as a failure.
 */
class UtilsAvatarTest {

    @Test
    fun `an http url is handed back untouched`() {
        val url = "http://example.com/a.jpg"

        assertEquals(url, resolveHeartsPagesAvatar(url))
    }

    @Test
    fun `an https url is handed back untouched`() {
        val url = "https://example.com/a.jpg"

        assertEquals(url, resolveHeartsPagesAvatar(url))
    }

    @Test
    fun `the scheme is matched whatever its case`() {
        // Not hypothetical: a url that arrives from a server or a push payload
        // is whatever that side wrote, and a capitalised scheme is still a url.
        assertEquals("HTTPS://example.com/a.jpg", resolveHeartsPagesAvatar("HTTPS://example.com/a.jpg"))
        assertEquals("Http://example.com/a.jpg", resolveHeartsPagesAvatar("Http://example.com/a.jpg"))
    }

    @Test
    fun `a path already carrying a file scheme is left alone`() {
        val url = "file:///data/user/0/com.example.app/files/avatar.png"

        assertEquals(url, resolveHeartsPagesAvatar(url))
    }

    @Test
    fun `an absolute path on disk becomes a file url`() {
        // The whole reason this function exists. The decrypted picture is
        // written to the app's own files and the path handed over is a real
        // file, not an asset name.
        assertEquals(
            "file:///data/user/0/com.example.app/files/avatar.png",
            resolveHeartsPagesAvatar("/data/user/0/com.example.app/files/avatar.png"),
        )
    }

    @Test
    fun `a relative name is still treated as a bundled asset`() {
        // Upstream's behaviour, kept: this is what a Flutter asset path looks
        // like, and the plugin's own example app passes one.
        assertEquals(
            "file:///android_asset/flutter_assets/assets/test.png",
            resolveHeartsPagesAvatar("assets/test.png"),
        )
    }
}
