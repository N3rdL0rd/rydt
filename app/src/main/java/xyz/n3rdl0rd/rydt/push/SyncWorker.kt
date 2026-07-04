package xyz.n3rdl0rd.rydt.push

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import xyz.n3rdl0rd.rydt.data.Game
import xyz.n3rdl0rd.rydt.data.GamesRepository
import xyz.n3rdl0rd.rydt.data.ReadState
import xyz.n3rdl0rd.rydt.data.TokenStore
import xyz.n3rdl0rd.rydt.notify.Notifier
import java.util.concurrent.TimeUnit

/**
 * Fetches games, diffs against locally stored last-seen state, and fires notifications.
 * Used both as the ~15min periodic safety net and as the one-off job triggered by an MQTT message.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val appContext = applicationContext
        val tokenStore = TokenStore(appContext)
        val token = tokenStore.getToken()
        if (token.isNullOrBlank()) return Result.success()

        val readState = ReadState(appContext)
        val repository = GamesRepository(tokenStore)

        return try {
            val snapshot = repository.fetchGames()
            Notifier.ensureChannels(appContext)

            val yourTurnGames = mutableListOf<Game>()
            val smackTalkGames = mutableListOf<Game>()

            for (game in snapshot.games) {
                val turnKey = game.gameTurnRangeKey ?: 0L

                if (game.currentPlayerSteamId == snapshot.selfSteamId && turnKey > 1) {
                    val lastNotified = readState.lastNotifiedTurn(game.gameId)
                    if (turnKey != lastNotified) {
                        yourTurnGames.add(game)
                        readState.markTurnNotified(game.gameId, turnKey)
                    }
                }

                val latestPost = game.latestDiscoursePostNumber ?: 0L
                if (latestPost > 0) {
                    val lastRead = readState.lastRead(game.gameId)
                    if (latestPost > lastRead) {
                        smackTalkGames.add(game)
                    }
                }
            }

            if (yourTurnGames.isNotEmpty()) {
                Notifier.showYourTurn(appContext, yourTurnGames.map { it.displayName })
            }

            if (smackTalkGames.isNotEmpty()) {
                Notifier.showSmackTalk(appContext, smackTalkGames.map { it.displayName })
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "rydt_periodic_sync"
        private const val ONE_OFF_WORK_NAME = "rydt_one_off_sync"

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun enqueueOneOff(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_OFF_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
