package com.jarvis.c31
import android.app.*
import android.content.Intent
import android.os.*
class JarvisService : Service() {
 override fun onBind(i: Intent?): IBinder? = null
 override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
  val nm = getSystemService(NotificationManager::class.java)
  nm.createNotificationChannel(NotificationChannel("jarvis", "Jarvis", 2))
  val n = Notification.Builder(this, "jarvis").setContentTitle("Jarvis listening, sir").setSmallIcon(17301659).build()
  startForeground(1, n)
  return START_STICKY
 }
}
