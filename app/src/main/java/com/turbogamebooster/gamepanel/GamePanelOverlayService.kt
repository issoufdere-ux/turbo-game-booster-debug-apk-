package com.turbogamebooster.gamepanel

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.turbogamebooster.TurboGameBoosterApp
import com.turbogamebooster.boost.BoostManager
import com.turbogamebooster.boost.GamingSession
import com.turbogamebooster.core.ForegroundHelper
import com.turbogamebooster.crosshair.CrosshairOverlayService
import com.turbogamebooster.performance.PerformanceMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Game Panel : bouton flottant déplaçable qui ouvre un petit panneau compact
 * (Boost, Crosshair, Key Mapping on/off, infos RAM/batterie, fin de session).
 */
class GamePanelOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var monitor: PerformanceMonitor
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private var infoText: TextView? = null
    private var crosshairButton: TextView? = null
    private var mappingButton: TextView? = null
    private var gamePackage: String? = null

    private val bubbleParams = overlayParams(0, 300)
    private val panelParams = overlayParams(0, 300)

    private val infoUpdater = object : Runnable {
        override fun run() {
            updateInfo()
            handler.postDelayed(this, 2000)
        }
    }

    private val app: TurboGameBoosterApp get() = application as TurboGameBoosterApp

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        monitor = PerformanceMonitor(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ok = ForegroundHelper.startForeground(
            this, NOTIF_ID, "Game Panel actif", ForegroundHelper.specialUseType
        )
        if (!ok || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        gamePackage = intent?.getStringExtra(EXTRA_GAME_PACKAGE) ?: app.prefs.selectedGamePackage
        showBubble()
        return START_NOT_STICKY
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun overlayParams(x: Int, y: Int): WindowManager.LayoutParams {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = x
        params.y = y
        return params
    }

    private fun showBubble() {
        if (bubble != null) return
        val view = TextView(this)
        view.text = "⚡"
        view.textSize = 20f
        view.gravity = Gravity.CENTER
        view.setTextColor(Color.parseColor("#001B13"))
        view.minWidth = dp(44)
        view.minHeight = dp(44)
        val shape = GradientDrawable()
        shape.shape = GradientDrawable.OVAL
        shape.setColor(Color.parseColor("#00E5A8"))
        view.background = shape
        makeDraggable(view, bubbleParams) { togglePanel() }
        try {
            windowManager.addView(view, bubbleParams)
            bubble = view
            isRunning = true
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun makeDraggable(view: View, params: WindowManager.LayoutParams, onClick: () -> Unit) {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    try {
                        windowManager.updateViewLayout(view, params)
                    } catch (e: Exception) {
                        // vue retirée entre-temps
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onClick()
                    true
                }
                else -> false
            }
        }
    }

    private fun togglePanel() {
        if (panel == null) showPanel() else hidePanel()
    }

    private fun actionButton(label: String, onClick: () -> Unit): TextView {
        val button = TextView(this)
        button.text = label
        button.setTextColor(Color.WHITE)
        button.textSize = 13f
        button.setPadding(dp(12), dp(8), dp(12), dp(8))
        val shape = GradientDrawable()
        shape.cornerRadius = dp(8).toFloat()
        shape.setColor(Color.parseColor("#2A2D3A"))
        button.background = shape
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(6)
        button.layoutParams = lp
        button.setOnClickListener { onClick() }
        return button
    }

    private fun showPanel() {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(dp(12), dp(12), dp(12), dp(12))
        val shape = GradientDrawable()
        shape.cornerRadius = dp(14).toFloat()
        shape.setColor(Color.parseColor("#F01B1D26"))
        container.background = shape

        val info = TextView(this)
        info.setTextColor(Color.parseColor("#C9CBD6"))
        info.textSize = 12f
        infoText = info
        container.addView(info)

        container.addView(actionButton("⚡ BOOST") { runBoost() })
        val crosshair = actionButton(crosshairLabel()) { toggleCrosshair() }
        crosshairButton = crosshair
        container.addView(crosshair)
        val mapping = actionButton(mappingLabel()) { toggleMapping() }
        mappingButton = mapping
        container.addView(mapping)
        container.addView(actionButton("Terminer la session") { GamingSession.end(this) })
        container.addView(actionButton("Fermer le panneau") { hidePanel() })

        panelParams.x = bubbleParams.x + dp(52)
        panelParams.y = bubbleParams.y
        try {
            windowManager.addView(container, panelParams)
            panel = container
            updateInfo()
            handler.postDelayed(infoUpdater, 2000)
        } catch (e: Exception) {
            panel = null
        }
    }

    private fun hidePanel() {
        handler.removeCallbacks(infoUpdater)
        panel?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {
                // déjà retiré
            }
        }
        panel = null
        infoText = null
        crosshairButton = null
        mappingButton = null
    }

    private fun updateInfo() {
        val s = monitor.snapshot()
        val temp = s.batteryTemperatureCelsius?.let { " • %.1f°C".format(it) } ?: ""
        infoText?.text = "RAM libre ${s.freeRamMb} / ${s.totalRamMb} Mo\nBatterie ${s.batteryPercent}%$temp"
    }

    private fun runBoost() {
        scope.launch {
            Toast.makeText(this@GamePanelOverlayService, "Boost en cours…", Toast.LENGTH_SHORT).show()
            val result = BoostManager(this@GamePanelOverlayService).runBoost(gamePackage, true, true)
            val message = if (result.success) {
                "BOOST ACTIVÉ — RAM libre ${result.freeRamMbAfter} Mo"
            } else {
                "Aucune optimisation disponible"
            }
            Toast.makeText(this@GamePanelOverlayService, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun crosshairLabel(): String =
        if (CrosshairOverlayService.isRunning) "Crosshair : ON" else "Crosshair : OFF"

    private fun mappingLabel(): String =
        if (app.prefs.keyMappingEnabled) "Key Mapping : ON" else "Key Mapping : OFF"

    private fun toggleCrosshair() {
        if (CrosshairOverlayService.isRunning) {
            CrosshairOverlayService.stop(this)
        } else {
            scope.launch {
                val pkg = gamePackage
                val profile = if (pkg != null) app.database.gameProfileDao().firstForGame(pkg) else null
                CrosshairOverlayService.start(
                    this@GamePanelOverlayService,
                    profile?.crosshairStyleId ?: "cross",
                    profile?.crosshairSizeDp ?: 32,
                    profile?.crosshairOffsetX ?: 0,
                    profile?.crosshairOffsetY ?: 0
                )
            }
        }
        handler.postDelayed({ crosshairButton?.text = crosshairLabel() }, 400)
    }

    private fun toggleMapping() {
        app.prefs.keyMappingEnabled = !app.prefs.keyMappingEnabled
        mappingButton?.text = mappingLabel()
    }

    override fun onDestroy() {
        hidePanel()
        bubble?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {
                // déjà retiré
            }
        }
        bubble = null
        isRunning = false
        scope.cancel()
        handler.removeCallbacksAndMessages(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_GAME_PACKAGE = "game_package"
        private const val NOTIF_ID = 1001

        @Volatile
        var isRunning = false
            private set

        fun start(context: Context, gamePackage: String?) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, GamePanelOverlayService::class.java)
                    .putExtra(EXTRA_GAME_PACKAGE, gamePackage)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GamePanelOverlayService::class.java))
        }
    }
}
