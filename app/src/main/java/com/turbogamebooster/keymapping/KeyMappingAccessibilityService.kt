package com.turbogamebooster.keymapping

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.turbogamebooster.TurboGameBoosterApp
import com.turbogamebooster.storage.AppDatabase
import com.turbogamebooster.storage.AppPrefs
import com.turbogamebooster.storage.KeyMappingControlEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Key Mapping sans root : un clavier PHYSIQUE branché au téléphone est traduit en
 * appuis tactiles simulés (AccessibilityService.dispatchGesture).
 *
 * Limites réelles (Android) :
 *  - la souris n'est pas gérable : les boutons de souris ne sont pas transmis
 *    aux services d'accessibilité ;
 *  - un appui est un "tap" bref, pas un appui maintenu ;
 *  - le joystick est rejoué par segments de 220 ms tant que les touches sont tenues.
 * Le mapping n'est actif que lorsqu'un jeu de la bibliothèque est au premier plan.
 */
class KeyMappingAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())

    private var activeGamePackage: String? = null
    private var tapControls: Map<Int, KeyMappingControlEntity> = emptyMap()
    private var joystickControls: List<KeyMappingControlEntity> = emptyList()
    private val heldKeys = HashSet<Int>()
    private var joystickActive = false

    private val database: AppDatabase get() = (application as TurboGameBoosterApp).database
    private val prefs: AppPrefs get() = (application as TurboGameBoosterApp).prefs

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        // Ignorer notre propre app, la barre système et le clavier à l'écran.
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == currentImePackage()) return
        if (pkg == activeGamePackage) return
        scope.launch {
            val isGame = withContext(Dispatchers.IO) { database.gameDao().findByPackage(pkg) != null }
            if (isGame) {
                activeGamePackage = pkg
                loadProfile(pkg)
            } else {
                activeGamePackage = null
                tapControls = emptyMap()
                joystickControls = emptyList()
                heldKeys.clear()
            }
        }
    }

    private fun currentImePackage(): String? =
        Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')

    private suspend fun loadProfile(pkg: String) {
        val loaded = withContext(Dispatchers.IO) {
            val dao = database.keyMappingDao()
            val profiles = dao.profilesForGame(pkg)
            val active = profiles.firstOrNull { it.isActive } ?: profiles.firstOrNull()
            if (active != null) dao.controlsOf(active.id) else emptyList()
        }
        tapControls = loaded.filter { it.controlType == "TAP" && it.keyCode != 0 }.associateBy { it.keyCode }
        joystickControls = loaded.filter { it.controlType == "JOYSTICK" }
    }

    private fun reloadCurrent() {
        val pkg = activeGamePackage ?: return
        scope.launch { loadProfile(pkg) }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (activeGamePackage == null || !prefs.keyMappingEnabled) return false
        val code = event.keyCode

        val tap = tapControls[code]
        if (tap != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) tapAt(tap)
            return true
        }

        val joystick = joystickControls.firstOrNull {
            code == it.keyUp || code == it.keyDown || code == it.keyLeft || code == it.keyRight
        }
        if (joystick != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                heldKeys.add(code)
                if (!joystickActive) {
                    joystickActive = true
                    dispatchJoystickStep(joystick)
                }
            } else if (event.action == KeyEvent.ACTION_UP) {
                heldKeys.remove(code)
            }
            return true
        }
        return false
    }

    private fun tapAt(control: KeyMappingControlEntity) {
        val (width, height) = screenSize()
        val path = Path()
        path.moveTo(control.xFraction * width, control.yFraction * height)
        val stroke = GestureDescription.StrokeDescription(path, 0, 60)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun dispatchJoystickStep(joystick: KeyMappingControlEntity) {
        val dx = (if (joystick.keyRight in heldKeys) 1 else 0) - (if (joystick.keyLeft in heldKeys) 1 else 0)
        val dy = (if (joystick.keyDown in heldKeys) 1 else 0) - (if (joystick.keyUp in heldKeys) 1 else 0)
        if (dx == 0 && dy == 0) {
            joystickActive = false
            return
        }
        val (width, height) = screenSize()
        val centerX = joystick.xFraction * width
        val centerY = joystick.yFraction * height
        val radius = joystick.sizeDp * resources.displayMetrics.density * 0.5f * joystick.sensitivity
        val length = sqrt((dx * dx + dy * dy).toFloat())
        val path = Path()
        path.moveTo(centerX, centerY)
        path.lineTo(centerX + dx / length * radius, centerY + dy / length * radius)
        val stroke = GestureDescription.StrokeDescription(path, 0, 220)
        val dispatched = dispatchGesture(
            GestureDescription.Builder().addStroke(stroke).build(),
            object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    dispatchJoystickStep(joystick)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    dispatchJoystickStep(joystick)
                }
            },
            handler
        )
        if (!dispatched) joystickActive = false
    }

    @Suppress("DEPRECATION")
    private fun screenSize(): Pair<Int, Int> {
        val metrics = DisplayMetrics()
        val manager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        manager.getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(metrics)
        return Pair(metrics.widthPixels, metrics.heightPixels)
    }

    override fun onInterrupt() {
        heldKeys.clear()
        joystickActive = false
    }

    override fun onDestroy() {
        instance = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: KeyMappingAccessibilityService? = null

        /** À appeler après une sauvegarde dans l'éditeur pour recharger le profil actif. */
        fun reload() {
            instance?.handler?.post { instance?.reloadCurrent() }
        }
    }
}
