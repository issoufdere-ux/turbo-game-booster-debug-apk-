package com.turbogamebooster.crosshair

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.turbogamebooster.core.ForegroundHelper

/**
 * Crosshair : simple superposition visuelle. FLAG_NOT_TOUCHABLE => les touches
 * passent à travers, il ne gêne jamais le gameplay.
 */
class CrosshairOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var view: View? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ok = ForegroundHelper.startForeground(
            this, NOTIF_ID, "Crosshair actif", ForegroundHelper.specialUseType
        )
        if (!ok || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val style = intent?.getStringExtra(EXTRA_STYLE) ?: "cross"
        val sizeDp = intent?.getIntExtra(EXTRA_SIZE_DP, 32) ?: 32
        val offsetX = intent?.getIntExtra(EXTRA_OFFSET_X, 0) ?: 0
        val offsetY = intent?.getIntExtra(EXTRA_OFFSET_Y, 0) ?: 0
        show(style, sizeDp, offsetX, offsetY)
        return START_NOT_STICKY
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun show(style: String, sizeDp: Int, offsetX: Int, offsetY: Int) {
        hide()
        val crosshair = CrosshairView(this, style)
        val sizePx = dp(sizeDp)
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.CENTER
        params.x = dp(offsetX)
        params.y = dp(offsetY)
        try {
            windowManager.addView(crosshair, params)
            view = crosshair
            isRunning = true
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun hide() {
        view?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {
                // déjà retiré
            }
        }
        view = null
    }

    override fun onDestroy() {
        hide()
        isRunning = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_STYLE = "style"
        const val EXTRA_SIZE_DP = "size_dp"
        const val EXTRA_OFFSET_X = "offset_x"
        const val EXTRA_OFFSET_Y = "offset_y"
        private const val NOTIF_ID = 1002

        @Volatile
        var isRunning = false
            private set

        /** Relancer avec de nouveaux paramètres met simplement le réticule à jour. */
        fun start(context: Context, style: String, sizeDp: Int, offsetX: Int, offsetY: Int) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, CrosshairOverlayService::class.java)
                    .putExtra(EXTRA_STYLE, style)
                    .putExtra(EXTRA_SIZE_DP, sizeDp)
                    .putExtra(EXTRA_OFFSET_X, offsetX)
                    .putExtra(EXTRA_OFFSET_Y, offsetY)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, CrosshairOverlayService::class.java))
        }
    }
}

private class CrosshairView(context: Context, private val style: String) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF3B3B")
        strokeWidth = 4f
        this.style = Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f
        when (style) {
            "dot" -> {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, r * 0.12f, paint)
            }
            "circle" -> {
                paint.style = Paint.Style.STROKE
                canvas.drawCircle(cx, cy, r * 0.6f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, r * 0.06f, paint)
            }
            else -> {
                paint.style = Paint.Style.STROKE
                val gap = r * 0.18f
                canvas.drawLine(cx - r, cy, cx - gap, cy, paint)
                canvas.drawLine(cx + gap, cy, cx + r, cy, paint)
                canvas.drawLine(cx, cy - r, cx, cy - gap, paint)
                canvas.drawLine(cx, cy + gap, cx, cy + r, paint)
            }
        }
    }
}
