package dev.debarun.blrspotter.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.PathParser

/** Small bitmap markers drawn in code, so the map needs no image assets. */
object MapIcons {
    private fun dp(ctx: Context, v: Float) = v * ctx.resources.displayMetrics.density

    fun badge(ctx: Context, text: String, fill: Int, ink: Int, sizeDp: Float = 30f): Drawable {
        val s = dp(ctx, sizeDp).toInt()
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = ink; c.drawCircle(s / 2f, s / 2f, s / 2f, p)
        p.color = fill; c.drawCircle(s / 2f, s / 2f, s / 2f - dp(ctx, 2f), p)
        p.color = ink; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD; p.textSize = s * 0.46f
        c.drawText(text, s / 2f, s / 2f - (p.descent() + p.ascent()) / 2f, p)
        return BitmapDrawable(ctx.resources, bmp)
    }

    fun label(ctx: Context, text: String, fill: Int, ink: Int): Drawable {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.textSize = dp(ctx, 11f); p.typeface = Typeface.DEFAULT_BOLD
        val w = p.measureText(text) + dp(ctx, 14f)
        val h = dp(ctx, 20f)
        val bmp = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        p.color = fill
        c.drawRoundRect(RectF(0f, 0f, w, h), h / 2, h / 2, p)
        p.color = ink; p.textAlign = Paint.Align.CENTER
        c.drawText(text, w / 2, h / 2 - (p.descent() + p.ascent()) / 2, p)
        return BitmapDrawable(ctx.resources, bmp)
    }

    private val plane: Path by lazy { PathParser.createPathFromPathData(AppIcons.FLIGHT_PATH) }

    /** Aircraft glyph rotated to its true track (nose up = north). */
    fun aircraft(ctx: Context, color: Int, trackDeg: Float, sizeDp: Float = 26f): Drawable {
        val s = dp(ctx, sizeDp).toInt()
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val m = Matrix()
        m.postScale(s / 24f, s / 24f)
        m.postRotate(trackDeg, s / 2f, s / 2f)
        val path = Path(plane)
        path.transform(m)
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFF000000.toInt(); style = Paint.Style.STROKE; strokeWidth = dp(ctx, 2.5f); strokeJoin = Paint.Join.ROUND }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
        c.drawPath(path, outline)
        c.drawPath(path, fill)
        return BitmapDrawable(ctx.resources, bmp)
    }

    fun dot(ctx: Context, color: Int, sizeDp: Float = 16f): Drawable {
        val s = dp(ctx, sizeDp).toInt()
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFFFFFFFF.toInt(); c.drawCircle(s / 2f, s / 2f, s / 2f, p)
        p.color = color; c.drawCircle(s / 2f, s / 2f, s / 2f - dp(ctx, 3f), p)
        return BitmapDrawable(ctx.resources, bmp)
    }
}
