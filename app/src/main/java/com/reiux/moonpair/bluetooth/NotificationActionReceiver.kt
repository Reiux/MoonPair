package com.reiux.moonpair.bluetooth

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.prefs.AppPreferences

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DISMISS_NEARBY -> {
                AppPreferences.init(context.applicationContext)
                NearbyPairingManager.dismissCurrent(context.applicationContext, applyCooldown = true)
            }

            ACTION_SET_ANC -> {
                val km = context.getSystemService(KeyguardManager::class.java)
                if (km?.isDeviceLocked == true) return
                AppPreferences.init(context.applicationContext)
                val modeName = intent.getStringExtra(EXTRA_ANC_MODE) ?: return
                val mode = AncMode.entries.firstOrNull { it.name == modeName } ?: return
                MoondropProtocolClient.setAncMode(mode)
            }
        }
    }

    companion object {
        const val ACTION_SET_ANC = "${BuildConfig.APPLICATION_ID}.ACTION_SET_ANC"
        const val ACTION_DISMISS_NEARBY = "${BuildConfig.APPLICATION_ID}.ACTION_DISMISS_NEARBY"
        const val EXTRA_ANC_MODE = "extra_anc_mode"
    }
}
