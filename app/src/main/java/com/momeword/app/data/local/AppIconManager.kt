package com.momeword.app.data.local

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.momeword.app.MainActivity
import com.momeword.app.domain.model.AppIconStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Manages both:
 * 1. Built-in adaptive launcher icon presets via Manifest <activity-alias> (Android 9–17).
 * 2. User-imported gallery photo icons stored locally and pinned onto the Home Screen
 *    via Android's native ShortcutManagerCompat.requestPinShortcut (API 26+ / Android 9–17).
 */
class AppIconManager(private val context: Context) {

    private val customIconFile: File
        get() = File(context.filesDir, "custom_launcher_icon.png")

    fun applyIcon(target: AppIconStyle) {
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable target first so the app always has an active launcher entry during transition
        val targetComponent = ComponentName(pkg, target.aliasClassName)
        runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        AppIconStyle.entries.filter { it != target }.forEach { other ->
            val comp = ComponentName(pkg, other.aliasClassName)
            runCatching {
                pm.setComponentEnabledSetting(
                    comp,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    suspend fun importCustomIconFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                // Must use software allocator so we can crop and encode cleanly on all Android 9–17 GPUs
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width.coerceAtLeast(1)
                val h = info.size.height.coerceAtLeast(1)
                val maxSide = max(w, h)
                if (maxSide > 1024) {
                    val ratio = 1024f / maxSide.toFloat()
                    decoder.setTargetSize(
                        (w * ratio).roundToInt().coerceAtLeast(1),
                        (h * ratio).roundToInt().coerceAtLeast(1)
                    )
                }
            }

            val cropped = centerCropSquare(decoded, 512)
            if (decoded !== cropped) decoded.recycle()

            val target = customIconFile
            FileOutputStream(target).use { out ->
                cropped.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            cropped.recycle()
            target.absolutePath
        }
    }

    fun loadCustomIconBitmap(): Bitmap? {
        val file = customIconFile
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun clearCustomIcon() {
        runCatching {
            if (customIconFile.exists()) customIconFile.delete()
        }
    }

    fun isPinShortcutSupported(): Boolean =
        runCatching { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }.getOrDefault(false)

    /**
     * Pins the user's imported image directly onto the Android Home Screen as a native launcher icon.
     * - preventCrop = false: full-bleed adaptive icon (edge-to-edge on any launcher mask shape).
     * - preventCrop = true: safely inset inside the adaptive safe zone over an auto-sampled edge background
     *   so logos/portraits near corners are never clipped by circular or squircle masks.
     */
    fun pinCustomImageShortcut(label: String, preventCrop: Boolean): Result<String> {
        return runCatching {
            val rawBmp = loadCustomIconBitmap()
                ?: throw IllegalStateException("请先从相册导入一张图片作为图标")

            val cleanLabel = label.trim().ifBlank { "MomeWord" }.take(24)
            val prepared = prepareAdaptiveIconBitmap(rawBmp, preventCrop)
            rawBmp.recycle()

            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                prepared.recycle()
                throw IllegalStateException("当前桌面暂不支持直接创建快捷图标，请在系统应用设置中开启「桌面快捷方式」权限")
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val shortcutId = "momeword_custom_icon_${System.currentTimeMillis()}"
            val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
                .setShortLabel(cleanLabel)
                .setLongLabel(cleanLabel)
                .setIcon(IconCompat.createWithAdaptiveBitmap(prepared))
                .setIntent(launchIntent)
                .build()

            val dispatched = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (!dispatched) {
                throw IllegalStateException("系统桌面未响应图标创建请求，请先在应用权限中开启「桌面快捷方式」")
            }
            "已向桌面发送「$cleanLabel」自定义图标请求，请在系统弹窗确认（如小米/华为/OPPO 未弹窗，请点下方打开权限开启「桌面快捷方式」）"
        }
    }

    private fun centerCropSquare(src: Bitmap, targetSize: Int): Bitmap {
        val side = min(src.width, src.height).coerceAtLeast(1)
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val srcRect = Rect(left, top, left + side, top + side)
        val dstRect = Rect(0, 0, targetSize, targetSize)
        canvas.drawBitmap(src, srcRect, dstRect, paint)
        return out
    }

    private fun prepareAdaptiveIconBitmap(squareSrc: Bitmap, preventCrop: Boolean): Bitmap {
        val size = 432
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (!preventCrop) {
            // Full-bleed edge-to-edge photo
            canvas.drawBitmap(squareSrc, null, Rect(0, 0, size, size), paint)
        } else {
            // Auto-sample corner pixels for a harmonious matte frame, then place image inside safe zone (~70%)
            val edgeBg = sampleHarmoniousBackground(squareSrc)
            canvas.drawColor(edgeBg)
            val inset = (size * 0.155f).roundToInt()
            val dst = RectF(
                inset.toFloat(),
                inset.toFloat(),
                (size - inset).toFloat(),
                (size - inset).toFloat()
            )
            canvas.drawBitmap(squareSrc, null, dst, paint)
        }
        return out
    }

    private fun sampleHarmoniousBackground(bmp: Bitmap): Int {
        val w = bmp.width.coerceAtLeast(1)
        val h = bmp.height.coerceAtLeast(1)
        val samples = listOf(
            bmp.getPixel(0, 0),
            bmp.getPixel(w - 1, 0),
            bmp.getPixel(0, h - 1),
            bmp.getPixel(w - 1, h - 1)
        )
        val opaque = samples.filter { Color.alpha(it) > 180 }
        if (opaque.isEmpty()) return Color.rgb(246, 243, 236) // Warm porcelain fallback for transparent PNGs
        val r = opaque.map { Color.red(it) }.average().roundToInt()
        val g = opaque.map { Color.green(it) }.average().roundToInt()
        val b = opaque.map { Color.blue(it) }.average().roundToInt()
        return Color.rgb(r, g, b)
    }
}
