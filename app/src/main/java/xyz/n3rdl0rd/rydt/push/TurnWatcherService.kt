package xyz.n3rdl0rd.rydt.push

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.hivemq.client.mqtt.MqttClient
import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import xyz.n3rdl0rd.rydt.BuildConfig
import xyz.n3rdl0rd.rydt.data.ApiClient
import xyz.n3rdl0rd.rydt.data.TokenStore
import xyz.n3rdl0rd.rydt.notify.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Foreground service that holds an AWS IoT MQTT-over-WSS connection open, mirroring the desktop
 * client's configureIot(): a message on the per-user topic just means "re-fetch games now", so we
 * enqueue a SyncWorker one-off job rather than acting on message content.
 *
 * Uses a pure-Java MQTT client (HiveMQ MQTT Client) with a hand-signed SigV4 WebSocket URL rather
 * than AWS's official IoT device SDK, whose native (aws-crt) library ships only Linux glibc/musl
 * binaries and crashes on Android (ExceptionInInitializerError / "Unable to unpack AWS CRT library").
 */
class TurnWatcherService : Service() {

    private var client: Mqtt3AsyncClient? = null
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannels(this)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            Notifier.watcherNotification(this),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            runCatching { connect() }
        }
        return START_STICKY
    }

    private suspend fun connect() {
        if (client != null) return

        val tokenStore = TokenStore(applicationContext)
        val token = tokenStore.getToken() ?: return
        val steamId = runCatching {
            ApiClient.create { token }.steamProfile().steamid
        }.getOrNull() ?: return

        val query = AwsSigV4.presignWebsocketQuery(
            host = BuildConfig.IOT_ENDPOINT,
            region = BuildConfig.IOT_REGION,
            accessKey = BuildConfig.IOT_ACCESS_KEY,
            secretKey = BuildConfig.IOT_SECRET_KEY,
        )

        val topic = "/pydt/prod/user/$steamId/gameupdate"
        val clientId = "rydt-$steamId-${UUID.randomUUID()}"

        val mqttClient = MqttClient.builder()
            .useMqttVersion3()
            .identifier(clientId)
            .serverHost(BuildConfig.IOT_ENDPOINT)
            .serverPort(443)
            .sslWithDefaultConfig()
            .webSocketConfig()
            .serverPath("mqtt")
            .queryString(query)
            .applyWebSocketConfig()
            .automaticReconnectWithDefaultConfig()
            .buildAsync()

        client = mqttClient

        mqttClient.connect().get()
        mqttClient.subscribeWith()
            .topicFilter(topic)
            .qos(MqttQos.AT_LEAST_ONCE)
            .callback { _ -> SyncWorker.enqueueOneOff(applicationContext) }
            .send()
            .get()

        // Connected: drop the required-for-startForeground notification. Relies on the user having
        // exempted the app from battery optimization so the process isn't reclaimed once backgrounded.
        stopForeground(STOP_FOREGROUND_REMOVE)

        // Safety-net poll immediately on (re)connect, same as desktop's initial safeLoadGames().
        SyncWorker.enqueueOneOff(applicationContext)
    }

    override fun onDestroy() {
        client?.disconnect()
        client = null
        scope.coroutineContext[Job]?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 42
    }
}
