package de.kewl.fullscreendy.mqtt

import android.os.Handler
import android.os.Looper
import android.util.Log
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

data class MqttConfig(
    val host: String,
    val port: Int,
    val tls: Boolean,
    val username: String,
    val password: String,
    val clientId: String,
    /** Topic-Wildcard, das abonniert wird, z. B. "fhem/tablet/tablet1/cmd/#". */
    val commandTopic: String,
    /** Last-Will Topic (Online/Offline-Status). */
    val statusTopic: String,
)

/**
 * Dünner Wrapper um den Paho MQTT-Client mit Auto-Reconnect und Last-Will.
 * Läuft komplett im [de.kewl.fullscreendy.service.KioskService].
 */
class MqttManager(
    private val onCommand: (topic: String, payload: String) -> Unit,
    private val onConnected: () -> Unit,
    private val onConnectionChanged: (Boolean) -> Unit = {},
) {
    @Volatile private var client: MqttAsyncClient? = null
    private var statusTopic: String = ""
    private val handler = Handler(Looper.getMainLooper())

    fun connect(cfg: MqttConfig) {
        disconnect()
        statusTopic = cfg.statusTopic
        // Ungültige Eingaben (Leerzeichen im Host, Wildcards im Topic) lehnt Paho per
        // Exception ab. Der Dienst darf daran nicht abstürzen.
        runCatching { open(cfg) }
            .onFailure { Log.e(TAG, "MQTT-Einstellungen ungültig", it) }
    }

    private fun open(cfg: MqttConfig) {
        val scheme = if (cfg.tls) "ssl" else "tcp"
        val uri = "$scheme://${cfg.host.trim()}:${cfg.port}"

        val c = MqttAsyncClient(uri, cfg.clientId, MemoryPersistence())
        c.setCallback(object : MqttCallbackExtended {
            override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                if (client !== c) {
                    // Inzwischen ersetzt. Paho verbietet disconnect() im Callback-Thread.
                    handler.post { runCatching { c.disconnect() } }
                    return
                }
                Log.i(TAG, "verbunden (reconnect=$reconnect) mit $serverURI")
                runCatching { c.subscribe(cfg.commandTopic, 1) }
                    .onFailure { Log.w(TAG, "subscribe fehlgeschlagen", it) }
                onConnectionChanged(true)
                onConnected()
            }

            override fun connectionLost(cause: Throwable?) {
                Log.w(TAG, "Verbindung verloren", cause)
                if (client === c) onConnectionChanged(false)
            }

            override fun messageArrived(topic: String, message: MqttMessage) {
                onCommand(topic, String(message.payload, Charsets.UTF_8))
            }

            override fun deliveryComplete(token: IMqttDeliveryToken?) {}
        })

        val opts = MqttConnectOptions().apply {
            isAutomaticReconnect = true
            isCleanSession = true
            connectionTimeout = 10
            keepAliveInterval = 30
            if (cfg.username.isNotBlank()) {
                userName = cfg.username
                password = cfg.password.toCharArray()
            }
            setWill(cfg.statusTopic, "offline".toByteArray(), 1, true)
        }

        client = c
        firstConnect(c, opts)
    }

    /**
     * Pahos Auto-Reconnect greift erst nach einer erfolgreichen Verbindung. Ist der Broker
     * beim Start nicht erreichbar (WLAN nach dem Booten), muss die App selbst wiederholen.
     */
    private fun firstConnect(c: MqttAsyncClient, opts: MqttConnectOptions) {
        if (client !== c) return
        fun retry(cause: Throwable?) {
            Log.w(TAG, "connect fehlgeschlagen, neuer Versuch in ${RETRY_MS / 1000} s", cause)
            handler.postDelayed({ firstConnect(c, opts) }, RETRY_MS)
        }
        runCatching {
            c.connect(opts, null, object : IMqttActionListener {
                override fun onSuccess(token: IMqttToken?) {}
                override fun onFailure(token: IMqttToken?, cause: Throwable?) = retry(cause)
            })
        }.onFailure { retry(it) }
    }

    fun publish(topic: String, payload: String, retained: Boolean = false, qos: Int = 0) {
        val c = client ?: return
        if (!c.isConnected) return
        runCatching {
            c.publish(topic, MqttMessage(payload.toByteArray(Charsets.UTF_8)).apply {
                this.qos = qos
                isRetained = retained
            })
        }.onFailure { Log.w(TAG, "publish auf $topic fehlgeschlagen", it) }
    }

    /** Meldet sich ab. Nach einem regulären Abmelden sendet der Broker kein Last-Will. */
    fun disconnect() {
        val c = client ?: return
        publish(statusTopic, "offline", retained = true, qos = 1)
        client = null
        handler.removeCallbacksAndMessages(null)
        runCatching { if (c.isConnected) c.disconnectForcibly(500, 500) }
        runCatching { c.close() }
        onConnectionChanged(false)
    }

    companion object {
        private const val TAG = "MqttManager"
        private const val RETRY_MS = 15_000L
    }
}
