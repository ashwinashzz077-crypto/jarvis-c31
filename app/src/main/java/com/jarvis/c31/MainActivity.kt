package com.jarvis.c31
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
class MainActivity : Activity(), TextToSpeech.OnInitListener {
 private lateinit var status: TextView
 private lateinit var tts: TextToSpeech
 private var rec: SpeechRecognizer? = null
 private val handler = Handler(Looper.getMainLooper())
 private var active = false
 override fun onCreate(b: Bundle?) {
  super.onCreate(b)
  tts = TextToSpeech(this, this)
  status = TextView(this).apply { text = "Jarvis Online, sir"; textSize = 26f; gravity = Gravity.CENTER }
  val btn = Button(this).apply { text = "Start Listening"; textSize = 20f; setOnClickListener { active = true; listen() } }
  val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(40,40,40,40); addView(status); addView(btn) }
  setContentView(layout)
  if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
   requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
  } else {
   handler.postDelayed({ active = true; listen() }, 1500)
  }
 }
 override fun onInit(s: Int) { if (s == TextToSpeech.SUCCESS) tts.language = Locale.US }
 private fun restart(d: Long) { if (active) handler.postDelayed({ listen() }, d) }
 private fun listen() {
  if (!active) return
  status.text = "Listening for Jarvis, sir..."
  try {
   rec?.destroy()
   rec = SpeechRecognizer.createSpeechRecognizer(this)
   rec?.setRecognitionListener(object : RecognitionListener {
    override fun onResults(r: Bundle?) {
     val heard = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.lowercase() ?: ""
     if (heard.contains("jarvis")) {
      status.text = "Yes, sir?"
      tts.speak("Yes, sir?", TextToSpeech.QUEUE_FLUSH, null, "j")
      restart(2200)
     } else { status.text = "Heard: $heard"; restart(600) }
    }
    override fun onError(e: Int) { restart(900) }
    override fun onReadyForSpeech(p: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(v: Float) {}
    override fun onBufferReceived(v: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(p: Bundle?) {}
    override fun onEvent(t: Int, p: Bundle?) {}
   })
   val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
   rec?.startListening(i)
  } catch (e: Exception) { status.text = "Tap Start Listening, sir" }
 }
 override fun onDestroy() { active = false; rec?.destroy(); tts.shutdown(); super.onDestroy() }
}
