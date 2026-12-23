package com.turbogamebooster.boost

import android.content.Context
import android.content.Intent
import com.turbogamebooster.crosshair.CrosshairOverlayService
import com.turbogamebooster.gamepanel.GamePanelOverlayService
import com.turbogamebooster.network.GameTrafficPriorityVpnService

/** Fin de session : coupe overlays + VPN local et restaure "Ne pas déranger". */
object GamingSession {
    fun end(context: Context) {
        val app = context.applicationContext
        app.stopService(Intent(app, CrosshairOverlayService::class.java))
        app.stopService(Intent(app, GameTrafficPriorityVpnService::class.java))
        BoostManager(app).restoreDnd()
        app.stopService(Intent(app, GamePanelOverlayService::class.java))
    }
}
