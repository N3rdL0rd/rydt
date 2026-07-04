package xyz.n3rdl0rd.rydt.push

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import xyz.n3rdl0rd.rydt.data.TokenStore

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        if (TokenStore(context).getToken().isNullOrBlank()) return

        SyncWorker.enqueuePeriodic(context)
        ContextCompat.startForegroundService(context, Intent(context, TurnWatcherService::class.java))
    }
}
