package com.jarvis.c31
import android.app.*
import android.content.Intent
import android.os.*
import org.vosk.Recognizer
import org.vosk.android.StorageService
import kotlin.concurrent.thread
class JarvisService : Service() {
 companion object { @Volatile var paused = false }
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
  startEar()
  return START_STICKY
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
   try {
    val minBuf = android.media.AudioRecord.getMinBufferSize(16000, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT)
    val ar = android.media.AudioRecord(android.media.MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, 8192))
    ar.startRecording(); if (ar.recordingState != 3) throw Exception("mic")
    val buf = ByteArray(4096)
    while (running) { if (paused) { try { ar.stop() } catch (e: Exception) {}; Thread.sleep(400); continue }; if (ar.recordingState != 3) ar.startRecording()
     val n = ar.read(buf, 0, buf.size); if (n <= 0) throw Exception("read")
     if (n > 0) {
      recognizer?.acceptWaveForm(buf, n)
      val t = (recognizer?.partialResult ?: "").lowercase()
      if (!t.contains("\"jarvis\"") || System.currentTimeMillis() - lastWake > 15000) armed = true
      if (armed && t.contains("\"jarvis\"") && !t.contains("[unk]") && System.currentTimeMillis() - lastWake > 8000) {
       lastWake = System.currentTimeMillis(); armed = false
       recognizer?.reset()
       recognizer?.reset()
       tts?.speak("Yes, sir?", android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "wake")
       val i = Intent(this@JarvisService, MainActivity::class.java)
       i.addFlags(268435456 or 67108864)
       i.putExtra("wake", true)
       try { startActivity(i) } catch (e: Exception) {}
      }
     }
    }
    ar.stop(); ar.release()
   } catch (e: Exception) { running = false; android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ startThread() }, 1500) }
  }
 }
 override fun onTaskRemoved(r: Intent?) { paused = false
  val i = Intent(this, JarvisService::class.java)
  val pi = PendingIntent.getService(this, 1, i, 201326592)
  val am = getSystemService(AlarmManager::class.java)
  am.set(0, System.currentTimeMillis() + 2000, pi)
  super.onTaskRemoved(r)
 }
}
