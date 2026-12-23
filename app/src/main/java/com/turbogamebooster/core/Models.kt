package com.turbogamebooster.core

import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import com.turbogamebooster.MainActivity

data class InstalledApp(val packageName: String, val label: String)

/** Libellé lisible d'une touche (ex. KEYCODE_W -> "W"). 0 = non assignée. */
fun keyLabel(code: Int): String =
    if (code == 0) "—" else KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")

/** Retrouve MainActivity depuis un Context Compose (qui peut être un ContextWrapper). */
fun Context.findMainActivity(): MainActivity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is MainActivity) return current
        current = current.baseContext
    }
    return null
}
