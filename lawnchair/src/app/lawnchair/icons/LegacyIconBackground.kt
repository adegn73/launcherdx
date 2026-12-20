package app.lawnchair.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import kotlin.math.abs
import kotlin.math.min

/**
 * Picks a background colour that fits an old-style (non-adaptive) app icon.
 *
 * Old icons are often a solid coloured shape (a red square with a white logo, say) with transparent
 * corners. Wrapping that in a white or black circle looks wrong. If the outer edge of the icon is a
 * single colour, that colour is used as the circle's background, so the icon's own shape melts into
 * it and the logo ends up on a circle of the icon's colour.
 *
 * Icons that do not have such an edge (a bare glyph on transparent, a photo, a strong gradient)
 * return null, and the caller keeps its normal background (white, or the user's lightness setting).
 */
object LegacyIconBackground {

    private const val TAG = "LegacyIconBackground"

    /** Icons are shrunk to this size before looking at their pixels. */
    private const val SAMPLE_SIZE = 64

    /** Pixels at least this opaque count as part of the icon's shape. */
    private const val OPAQUE_ALPHA = 240

    /** The icon must cover at least this much of its own bounding box (a circle covers ~0.78). */
    private const val MIN_FILL = 0.7f

    /** The shape must span at least this fraction of the icon canvas in both directions. */
    private const val MIN_SPAN = 0.5f

    /** How many pixels in from the edge of the shape count as "the edge". */
    private const val EDGE_BAND = 3

    private const val MIN_EDGE_PIXELS = 24

    /** An edge pixel counts as the same colour when no channel differs by more than this. */
    private const val MAX_CHANNEL_DISTANCE = 40

    /** Share of edge pixels that must have the same colour for the edge to count as one colour. */
    private const val MIN_CONSISTENT_SHARE = 0.8f

    /** Key of the on/off setting (Advanced icon settings > Match icon background). */
    const val PREF_KEY = "pref_matchIconBackground"

    /**
     * Returns an opaque colour that fits the icon, or null if the setting is off or the icon has no
     * uniform edge.
     */
    @JvmStatic
    fun fittingColor(context: Context, icon: Drawable): Int? = try {
        if (context.prefs.getBoolean(PREF_KEY, true)) sample(icon)?.let { analyse(it) } else null
    } catch (t: Throwable) {
        Log.w(TAG, "Could not pick a background colour for icon", t)
        null
    }

    private fun sample(icon: Drawable): IntArray? {
        val size = SAMPLE_SIZE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val source = (icon as? BitmapDrawable)?.bitmap
        if (source != null && source.config != Bitmap.Config.HARDWARE && !source.isRecycled) {
            // Plain bitmap icon: scale it without touching the shared drawable.
            val scaled = Bitmap.createScaledBitmap(source, size, size, true)
            val pixels = IntArray(size * size)
            scaled.getPixels(pixels, 0, size, 0, 0, size, size)
            if (scaled !== source) scaled.recycle()
            bitmap.recycle()
            return pixels
        }
        // Anything else (vector, layered, ...): draw it, and put its bounds back afterwards.
        val oldBounds = Rect(icon.bounds)
        icon.setBounds(0, 0, size, size)
        icon.draw(Canvas(bitmap))
        icon.bounds = oldBounds
        val pixels = IntArray(size * size)
        bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
        bitmap.recycle()
        return pixels
    }

    private fun analyse(pixels: IntArray): Int? {
        val size = SAMPLE_SIZE
        var minX = size
        var maxX = -1
        var minY = size
        var maxY = -1
        var opaque = 0
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (Color.alpha(pixels[y * size + x]) >= OPAQUE_ALPHA) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    opaque++
                }
            }
        }
        if (maxX < 0) return null

        val width = maxX - minX + 1
        val height = maxY - minY + 1
        if (width < size * MIN_SPAN || height < size * MIN_SPAN) return null
        if (opaque.toFloat() / (width * height) < MIN_FILL) return null

        // The colour of the shape's outer edge.
        var count = 0
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val p = pixels[y * size + x]
                if (Color.alpha(p) < OPAQUE_ALPHA) continue
                if (distanceToEdge(x, y, minX, maxX, minY, maxY) >= EDGE_BAND) continue
                count++
                sumR += Color.red(p)
                sumG += Color.green(p)
                sumB += Color.blue(p)
            }
        }
        if (count < MIN_EDGE_PIXELS) return null
        val avgR = (sumR / count).toInt()
        val avgG = (sumG / count).toInt()
        val avgB = (sumB / count).toInt()

        var consistent = 0
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val p = pixels[y * size + x]
                if (Color.alpha(p) < OPAQUE_ALPHA) continue
                if (distanceToEdge(x, y, minX, maxX, minY, maxY) >= EDGE_BAND) continue
                if (abs(Color.red(p) - avgR) <= MAX_CHANNEL_DISTANCE &&
                    abs(Color.green(p) - avgG) <= MAX_CHANNEL_DISTANCE &&
                    abs(Color.blue(p) - avgB) <= MAX_CHANNEL_DISTANCE
                ) {
                    consistent++
                }
            }
        }
        if (consistent.toFloat() / count < MIN_CONSISTENT_SHARE) return null

        return Color.rgb(avgR, avgG, avgB)
    }

    private fun distanceToEdge(x: Int, y: Int, minX: Int, maxX: Int, minY: Int, maxY: Int): Int =
        min(min(x - minX, maxX - x), min(y - minY, maxY - y))
}
