package com.example.tiklive
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap

class LiveWatcherService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val busy = ConcurrentHashMap.newKeySet<String>()   // الحسابات قيد التسجيل/الفحص
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("w", "المراقبة", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "w").setContentTitle("مراقبة بثوث تيك توك تعمل")
            .setSmallIcon(android.R.drawable.ic_media_play).setOngoing(true).build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        wake = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tiklive:w").apply { acquire() }
        scope.launch {
            while (isActive) {
                Prefs.users(this@LiveWatcherService).forEach { u ->
                    if (busy.add(u)) launch {
                        try { check(u) } catch (_: Exception) {} finally { busy.remove(u) }
                    }
                }
                delay(Prefs.intervalSec(this@LiveWatcherService) * 1000L)
            }
        }
        return START_STICKY
    }

    private suspend fun check(user: String) {
        val room = TikTokApi.roomId(user) ?: return
        if (!TikTokApi.isAlive(room)) return
        val url = TikTokApi.streamUrl(room, Prefs.quality(this)) ?: return
        Recorder.record(this, user, url)   // يبقى الحساب في busy حتى ينتهي البث
    }

    override fun onDestroy() { scope.cancel(); wake?.release(); super.onDestroy() }
}
