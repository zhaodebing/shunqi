/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.ui.sq

import android.content.ContentValues
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import li.gkd.app.app

actual fun saveRewardImage(kind: String): Boolean =
    try {
        val path = "composeResources/li.gkd.app.resources/drawable/reward_$kind.webp"
        val bytes = app.assets.open(path).use { it.readBytes() }
        val name = "shunqi_reward_$kind.png"
        // 转成 PNG 再写，部分相册不认 webp
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/瞬启")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            val uri =
                app.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
            app.contentResolver.openOutputStream(uri)?.use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            app.contentResolver.update(uri, values, null, null)
            true
        } else {
            val dir =
                File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "瞬启",
                )
            dir.mkdirs()
            val file = File(dir, name)
            file.outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            MediaScannerConnection.scanFile(app, arrayOf(file.absolutePath), null, null)
            true
        }
    } catch (_: Throwable) {
        false
    }
