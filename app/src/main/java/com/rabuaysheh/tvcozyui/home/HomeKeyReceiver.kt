package com.rabuaysheh.tvcozyui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.rabuaysheh.tvcozyui.MainActivity

/**
 * Phase 8 plan B: TCL's firmware always opens Google TV on the Home key, whatever Home app is chosen.
 * It also sends [ACTION] on every Home press, just before Google TV starts. We wait until Google TV
 * is up, then bring Cozy Home in front of it. Starting from the background is allowed because the app
 * already holds SYSTEM_ALERT_WINDOW (Phase 6). Nothing on the system is changed.
 */
class HomeKeyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val app = context.applicationContext
        val pending = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                app.startActivity(
                    Intent(app, MainActivity::class.java)
                        .setAction(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (e: RuntimeException) {
                Log.w("CozyHome", "Home key: couldn't bring Cozy Home to the front", e)
            } finally {
                pending.finish()
            }
        }, DELAY_MS)
    }

    companion object {
        const val ACTION = "tcl.sys.intent.action.ENTER_HOME"

        /** Google TV starts ~15 ms after the broadcast; give it time so we land on top, not under it. */
        const val DELAY_MS = 400L
    }
}
