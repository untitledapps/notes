package app.untitlednotes.system

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap

/** Bitmaps drawn for the task notification. */
object NotificationArt {
    /** The color dot in front of each task row. */
    fun dot(color: Int): Bitmap {
        val size = 40
        val bmp = createBitmap(size, size)
        Canvas(bmp).drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        return bmp
    }
}
