package xyz.n3rdl0rd.rydt.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import xyz.n3rdl0rd.rydt.R
import xyz.n3rdl0rd.rydt.ui.MainActivity

object Notifier {
    const val CHANNEL_TURNS = "rydt_turns"
    const val CHANNEL_SMACK = "rydt_smack"
    const val CHANNEL_WATCHER = "rydt_watcher"

    private const val NOTIF_ID_TURNS = 1001
    private const val NOTIF_ID_SMACK = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)

        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TURNS, "Your turn", NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SMACK, "Smack talk", NotificationManager.IMPORTANCE_DEFAULT),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_WATCHER, "Turn watcher status", NotificationManager.IMPORTANCE_MIN),
        )
    }

    private fun contentIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showYourTurn(context: Context, gameNames: List<String>) {
        val notification = NotificationCompat.Builder(context, CHANNEL_TURNS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Play Your Damn Turn!")
            .setContentText(gameNames.joinToString(", "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(gameNames.joinToString(", ")))
            .setContentIntent(contentIntent(context))
            .setAutoCancel(true)
            .build()

        context.getSystemService(NotificationManager::class.java).notify(NOTIF_ID_TURNS, notification)
    }

    fun showSmackTalk(context: Context, gameNames: List<String>) {
        val notification = NotificationCompat.Builder(context, CHANNEL_SMACK)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("New Smack Talk Message!")
            .setContentText(gameNames.joinToString(", "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(gameNames.joinToString(", ")))
            .setContentIntent(contentIntent(context))
            .setAutoCancel(true)
            .build()

        context.getSystemService(NotificationManager::class.java).notify(NOTIF_ID_SMACK, notification)
    }

    fun watcherNotification(context: Context): android.app.Notification =
        NotificationCompat.Builder(context, CHANNEL_WATCHER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("RYDT")
            .setContentText("Watching for your turn...")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setContentIntent(contentIntent(context))
            .build()
}
