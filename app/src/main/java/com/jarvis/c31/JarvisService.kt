package com.jarvis.c31
import android.app.*
import android.content.Intent
import android.os.*
import org.vosk.Recognizer
import org.vosk.android.StorageService
import kotlin.concurrent.thread
class JarvisService : Service() {
 private var recognizer: Recognizer? = null
 @Volatile private var running = false
 private var lastWake = 0L
 private var armed = true
 private var tts: android.speech.tts.TextToSpeech? = null
 override fun onBind(i: Intent?): IBinder? = null
 override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
  val nm = getSystemService(NotificationManager::class.java)
  nm.createNotificationChannel(NotificationChannel("jarvis", "Jarvis", 2))
  val n = Notification.Builder(this, "jarvis").setContentTitle("Jarvis listening, sir").setSmallIcon(17301659).build()
  try { startForeground(1, n, 128) } catch (e: Exception) { startForeground(1, n) }
  if (tts == null) tts = android.speech.tts.TextToSpeech(this) { tts?.language = java.util.Locale.UK; tts?.setPitch(0.78f) }
  startEar(); return START_STICKY
 }
 private fun startEar() {
  if (recognizer != null) { startThread(); return }
  StorageService.unpack(this, "model", "model2", { model ->
   try { recognizer = Recognizer(model, 16000.0f, "[\"jarvis\", \"[unk]\"]"); startThread() } catch (e: Exception) {}
  }, { e -> })
 }
 private fun startThread() {
  if (running || recognizer == null) return
  running = true
  thread {
   val sources = intArrayOf(7)
   var si = 0
   while (running) {
    try {
     val minBuf = android.media.AudioRecord.getMinBufferSize(16000, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT)
     val ar = android.media.AudioRecord(sources[si], 16000, android.media.AudioFormat.CHANNEL_IN_STEREO, android.media.AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, 16384))
     ar.startRecording()
     val buf = ByteArray(4096); var maxRms = 0.0; val end = System.currentTimeMillis() + 10000
     while (running && System.currentTimeMillis() < end) {
      val n = ar.read(buf, 0, buf.size)
      if (n > 0) {
       var sum = 0.0; var j = 0
       while (j + 1 < n) { val v = (buf[j].toInt() and 255) or (buf[j+1].toInt() shl 8); sum += v.toDouble() * v; j += 2 }
       val rms = kotlin.math.sqrt(sum / (n / 2)); if (rms > maxRms) maxRms = rms
       val mono = ByteArray(n / 2); var k = 0; var m = 0; while (m + 1 < n) { mono[k] = buf[m]; mono[k+1] = buf[m+1]; k += 2; m += 4 }; recognizer?.acceptWaveForm(mono, k)
       val t = (recognizer?.partialResult ?: "").lowercase()
       if (!t.contains("\"jarvis\"")) armed = true
       if (armed && t.contains("\"jarvis\"") && !t.contains("[unk]") && System.currentTimeMillis() - lastWake > 8000) {
        lastWake = System.currentTimeMillis(); armed = false; recognizer?.reset()
        tts?.speak("Yes, sir?", android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "wake")
        val i = Intent(this@JarvisService, MainActivity::class.java); i.addFlags(268435456 or 67108864); i.putExtra("wake", true)
        try { startActivity(i) } catch (e: Exception) {}
       }
      }
     }
     try { ar.stop() } catch (e: Exception) {}; ar.release()
     if (maxRms < 150) si = (si + 1) % sources.size
    } catch (e: Exception) { si = (si + 1) % sources.size; Thread.sleep(1000) }
   }
  }
 }
 override fun onTaskRemoved(r: Intent?) {
  val i = Intent(this, JarvisService::class.java)
  val pi = PendingIntent.getService(this, 1, i, 201326592)
  val am = getSystemService(AlarmManager::class.java)
  am.set(0, System.currentTimeMillis() + 2000, pi); super.onTaskRemoved(r)
 }
}
