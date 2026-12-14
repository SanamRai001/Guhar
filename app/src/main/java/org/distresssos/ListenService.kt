package org.distresssos

import android.app.*
import android.content.*
import android.hardware.*
import android.media.AudioManager
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import org.tensorflow.lite.task.audio.classifier.AudioClassifier
import kotlin.concurrent.thread

class ListenService : Service() {
    companion object { @Volatile var alive = false }

    @Volatile private var running = false

    private val falls = FallDetector()
    private var lastFall: Long? = null

    private val motion = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val (x, y, z) = e.values
            val g = kotlin.math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
            val now = SystemClock.elapsedRealtime()
            if (falls.onSample(g, now)) {
                lastFall = now
                Sos.send(this@ListenService, "Check on me: my phone detected a possible fall." + Sos.where(this@ListenService))
            }
        }
        override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    }

    private val battery = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) =
            Sos.send(c, "Check on me: my phone battery is very low." + Sos.where(c))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "SAFE") {
            Sos.send(this, "I'm safe. The earlier SOS can be ignored.")
            return START_NOT_STICKY
        }
        if (running) return START_NOT_STICKY
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("sos", "Listening", NotificationManager.IMPORTANCE_LOW))
        val prefs = getSharedPreferences("sos", 0)
        val scream = prefs.getBoolean("scream", false)
        var type = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        if (scream && android.os.Build.VERSION.SDK_INT >= 30)
            type = type or android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        androidx.core.app.ServiceCompat.startForeground(this, 1,
            notice(if (scream) "Listening for screams (experimental)" else "Safety service on"), type)
        prefs.edit().putBoolean("want", true).apply()
        alive = true
        Watchdog.schedule(this)
        running = true
        val sensors = getSystemService(SensorManager::class.java)
        sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?.takeIf { getSharedPreferences("sos", 0).getBoolean("falls", false) }?.let {
            sensors.registerListener(motion, it, SensorManager.SENSOR_DELAY_GAME)
        }
        registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_LOW))
        if (scream) thread { listen() }
        return START_NOT_STICKY
    }

    private fun notice(text: String): Notification {
        val safe = PendingIntent.getService(this, 0,
            Intent(this, ListenService::class.java).setAction("SAFE"), PendingIntent.FLAG_IMMUTABLE)
        val call = PendingIntent.getActivity(this, 3, Country.dial(Country.police(this)),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Builder(this, "sos")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Guhar")
            .setContentText(text)
            .addAction(Notification.Action.Builder(null, "I'm safe", safe).build())
            .addAction(Notification.Action.Builder(null, "Call emergency", call).build())
            .build()
    }

    private fun listen() {
        try {
            val model = AudioClassifier.createFromFile(this, "yamnet.tflite")
            val input = model.createInputTensorAudio()
            val record = model.createAudioRecord()
            val audio = getSystemService(AudioManager::class.java)
            val prefs = getSharedPreferences("sos", 0)
            val detector = if (prefs.getBoolean("sensitive", false)) Detector(threshold = 0.25f) else Detector()
            record.startRecording()
            while (running) {
                input.load(record)
                val score = model.classify(input)[0].categories
                    .firstOrNull { it.label == "Screaming" }?.score ?: 0f
                val now = SystemClock.elapsedRealtime()
                val fell = lastFall?.let { now - it < 60_000 } == true
                val repeated = detector.onScore(score, audio.isMusicActive, now)
                if (repeated || (fell && score >= 0.35f)) {
                    lastFall = null
                    Sos.alert(this)
                }
                Thread.sleep(500)
            }
            record.release()
            model.close()
        } catch (e: Exception) {
            Log.e("SOS", "Listening stopped", e)
            running = false
            alive = false
            getSystemService(NotificationManager::class.java)
                .notify(1, notice("NOT listening. Open the app to fix."))
        }
    }

    override fun onDestroy() {
        alive = false
        running = false
        getSystemService(SensorManager::class.java).unregisterListener(motion)
        try { unregisterReceiver(battery) } catch (e: IllegalArgumentException) {}
    }
}
