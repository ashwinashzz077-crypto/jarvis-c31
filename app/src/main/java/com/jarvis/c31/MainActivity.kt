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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener as WakeListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
class MainActivity : Activity(), TextToSpeech.OnInitListener {
 private lateinit var status: TextView
 private lateinit var keyBox: EditText
 private lateinit var history: TextView
 private lateinit var chatBox: EditText
 private lateinit var tts: TextToSpeech
 private var rec: SpeechRecognizer? = null
 private val handler = Handler(Looper.getMainLooper())
 private var active = false
 private var waitingQuestion = false
 private var repeatCount = 0
  private var wakeRecognizer: Recognizer? = null
  @Volatile private var wakeRunning = false
  private val wakeListener = object : WakeListener { override fun onPartialResult(h: String?) { val t = (h ?: "").lowercase(); if (jarvisSpeaking && (t.contains("stop") || t.contains("wait") || t.contains("okay") || t.contains("done") || t.contains("jarvis") || t.contains("done") || t.contains("jarvis"))) { tts.stop(); jarvisSpeaking=false; waitingQuestion = true; runOnUiThread { status.text = "Stopped, sir."; restart(700) } } else if (!tts.isSpeaking && t.contains("jarvis") && !waitingQuestion) { runOnUiThread { status.text = "Yes sir?"; waitingQuestion = true; restart(700) } } }; override fun onResult(h: String?) { runOnUiThread { if (::history.isInitialized) history.append(10.toChar().toString() + "WAKE: " + (h ?: "")) }; val t=(h ?: "").lowercase(); if (tts.isSpeaking && !t.contains("[unk]") && (t.contains("stop") || t.contains("wait") || t.contains("okay") || t.contains("done") || t.contains("jarvis"))) { tts.stop(); jarvisSpeaking=false; waitingQuestion=true; runOnUiThread { status.text=if (t.contains("jarvis")) "Yes sir?" else "Stopped, sir."; restart(700) } } }; override fun onFinalResult(h: String?) {}; override fun onError(e: Exception?) {}; override fun onTimeout() {} }
  private var executeFired = false
  private var speakId = 0
  private var lastPartId = ""
  private var jarvisSpeaking = false
 private var lastAction = ""
 override fun onCreate(b: Bundle?) {
  super.onCreate(b); if (intent?.getBooleanExtra("wake", false) == true) moveTaskToBack(true); intent?.removeExtra("wake"); window.addFlags(524288 + 2097152 + 128); setShowWhenLocked(true); setTurnScreenOn(true)
  try { startForegroundService(Intent(this, JarvisService::class.java)) } catch (e: Exception) {}
  tts = TextToSpeech(this, this)
tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() { override fun onStart(id: String?) {} override fun onDone(id: String?) { if (id == lastPartId) { jarvisSpeaking = false; runOnUiThread { restart(250) } } } override fun onError(id: String?) { if (id == lastPartId) { jarvisSpeaking = false; runOnUiThread { restart(700) } } } })
  status = TextView(this).apply { text = "J.A.R.V.I.S."; setTextColor(-16711681); textSize = 28f; gravity = Gravity.CENTER }
  keyBox = EditText(this).apply { hint = "Paste Gemini API key here"; inputType = 129; if (!getSharedPreferences("jarvis", MODE_PRIVATE).getString("key", "").isNullOrEmpty()) visibility = android.view.View.GONE }
  val save = Button(this).apply { text = "Save Key"; if (!getSharedPreferences("jarvis", MODE_PRIVATE).getString("key", "").isNullOrEmpty()) visibility = android.view.View.GONE; setOnClickListener {
   getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("key", keyBox.text.toString().trim()).apply()
   status.text = "Key saved, sir"
  } }
  val btn = Button(this).apply { text = "Start Listening"; textSize = 20f; setOnClickListener { active = true; listen() } }
  val icon = android.widget.ImageView(this); icon.setImageResource(R.drawable.ic_launcher); icon.layoutParams = LinearLayout.LayoutParams(320, 320)
  history = TextView(this); history.text = (getSharedPreferences("jarvis", MODE_PRIVATE).getString("history", "") ?: "") + 10.toChar().toString() + "--- Session " + java.text.SimpleDateFormat("dd MMM hh:mm a").format(java.util.Date()) + " ---"; history.setTextColor(-16711681); history.textSize = 15f; val scroll = android.widget.ScrollView(this); scroll.addView(history); scroll.layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
  chatBox = EditText(this); chatBox.hint = "Chat with Jarvis..."; chatBox.setTextColor(-1); chatBox.setHintTextColor(-7829368); chatBox.setBackgroundColor(-16777216); chatBox.isSingleLine = true; chatBox.imeOptions = 4; val sendBtn = Button(this); chatBox.setOnEditorActionListener { _, actionId, _ -> if (actionId == 4) { sendBtn.performClick(); true } else false }; sendBtn.text = "Send to Jarvis"; sendBtn.setOnClickListener { val q = chatBox.text.toString().trim(); if (q.isNotEmpty()) { chatBox.setText(""); askBrain(q); waitingQuestion = true; restart(7000) } }
  val clearBtn = Button(this); clearBtn.text = "Clear History"; clearBtn.setOnClickListener { history.text = "History cleared, sir."; getSharedPreferences("jarvis", MODE_PRIVATE).edit().remove("history").apply() }
  val historyBtn = Button(this); historyBtn.text = "☰ History"; historyBtn.setOnClickListener { scroll.visibility = if (scroll.visibility == android.view.View.VISIBLE) android.view.View.GONE else android.view.View.VISIBLE }
  val core=JarvisCoreView(this);core.layoutParams=LinearLayout.LayoutParams(-1,560)
 val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(40,40,40,40); setBackgroundColor(-16777216); setPadding(36, 36, 36, 36); gravity = 1; addView(historyBtn); addView(core); addView(icon); addView(status); addView(scroll); addView(chatBox); addView(sendBtn); addView(clearBtn); addView(keyBox); addView(save); addView(btn) }
  setContentView(layout)
 icon.visibility=8
 listOf(btn,sendBtn,clearBtn,historyBtn,save).forEach{b->b.minHeight=130;b.setOnTouchListener{v,e->if(e.action==0)v.animate().scaleX(.92f).scaleY(.92f).setDuration(110).start()else if(e.action==1)v.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(android.view.animation.OvershootInterpolator()).start();false}}
 scroll.alpha=0f;scroll.scaleY=.85f
 historyBtn.setOnClickListener{val sh=scroll.visibility!=0;if(sh){scroll.visibility=0;scroll.animate().alpha(1f).scaleY(1f).setDuration(320).start()}else scroll.animate().alpha(0f).scaleY(.85f).setDuration(220).withEndAction{scroll.visibility=8}.start()}
 chatBox.setOnFocusChangeListener{v,f->v.animate().scaleX(if(f)1.03f else 1f).scaleY(if(f)1.18f else 1f).setDuration(220).start()}
 layout.alpha=0f;layout.animate().alpha(1f).setDuration(700).start()
 handler.post(object:Runnable{override fun run(){val tx=status.text.toString().lowercase();core.state=when{jarvisSpeaking->3;tx.contains("thinking")->2;tx.contains("listening")||tx.contains("ask your")->1;tx.contains("sorry")||tx.contains("blocked")->4;else->0};handler.postDelayed(this,250)}})

  if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
   requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS), 1)
  } else {
   handler.postDelayed({ active = true; if (intent?.getBooleanExtra("wake", false) == true) { waitingQuestion = true; moveTaskToBack(true); intent?.removeExtra("wake") }; listen() }, 500)
  }
 }
 override fun onNewIntent(i: Intent?) { super.onNewIntent(i); setIntent(i); if (i?.getBooleanExtra("wake", false) == true) { waitingQuestion = true; active = true; i.removeExtra("wake"); handler.postDelayed({ listen() }, 1800); handler.postDelayed({ moveTaskToBack(true) }, 2300) } }
  override fun onInit(s: Int) { if (s == TextToSpeech.SUCCESS) tts.language = Locale.UK; tts.setPitch(0.78f); tts.setSpeechRate(1.05f); val v = tts.voices?.firstOrNull { it.locale.country == "GB" && (it.name.contains("gbb") || it.name.contains("gbd") || it.name.lowercase().contains("male")) }; if (v != null) tts.voice = v }
 private fun restart(d: Long) { if (active) handler.postDelayed({ listen() }, d) }
 private fun contactNames(): ArrayList<String> { val names = arrayListOf("Enosh", "Jarvis"); try { val c = contentResolver.query(android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME), null, null, null); if (c != null) { while (c.moveToNext()) { val n = c.getString(0); if (!n.isNullOrBlank() && !names.contains(n)) names.add(n) }; c.close() } } catch (e: Exception) {}; return names }
   private fun startWake() { if (wakeRecognizer != null) { startWakeThread(); return }; StorageService.unpack(this, "model", "model2", { model -> try { wakeRecognizer = Recognizer(model, 16000.0f, "[\"jarvis\", \"stop\", \"wait\", \"okay\", \"done\", \"[unk]\"]"); runOnUiThread { if (::history.isInitialized) history.append(10.toChar().toString() + "WAKE READY") }; if (jarvisSpeaking) startWakeThread() } catch (e: Exception) {} }, { e -> }) }
  private fun startWakeThread() { if (wakeRunning || wakeRecognizer == null) return; wakeRunning = true; kotlin.concurrent.thread { try { val minBuf = android.media.AudioRecord.getMinBufferSize(16000, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT); val ar = android.media.AudioRecord(android.media.MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, 8192)); try { if (android.media.audiofx.AcousticEchoCanceler.isAvailable()) android.media.audiofx.AcousticEchoCanceler.create(ar.audioSessionId)?.enabled = true } catch (e: Exception) {}; ar.startRecording(); val buf = ByteArray(4096); while (wakeRunning) { val n = ar.read(buf, 0, buf.size); if (n > 0) { wakeRecognizer?.acceptWaveForm(buf, n); wakeListener.onPartialResult(wakeRecognizer?.partialResult) } }; ar.stop(); ar.release() } catch (e: Exception) { wakeRunning = false } } }
  private fun stopWakeThread() { wakeRunning = false }
private fun speak(t: String) { try { rec?.cancel() } catch (e: Exception) {}; jarvisSpeaking = true; if (wakeRecognizer != null) { startWake(); android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ speakNow(t) }, 350) } else speakNow(t) }
  private fun speakNow(t: String) { waitingQuestion = true; jarvisSpeaking = true; speakId++; val myId = speakId;  runOnUiThread { status.text = t; if (::history.isInitialized) history.append(10.toChar().toString() + "Jarvis: " + t); getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("history", history.text.toString()).apply() }; val parts = t.split(Regex("(?<=[.!?]) ")); parts.forEachIndexed { idx, part -> lastPartId = myId.toString() + "_" + idx; tts.speak(part, if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.6f) }, myId.toString() + "_" + idx) } }
 private fun torch(lowQ: String) { lastAction = "flashlight"; try { val cm = getSystemService(android.hardware.camera2.CameraManager::class.java); var id = cm.cameraIdList[0]; for (c in cm.cameraIdList) if (cm.getCameraCharacteristics(c).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) id = c; cm.setTorchMode(id, (lowQ.contains("off") || lowQ.endsWith("of")) == false); speak("Flashlight done, sir.") } catch (e: Exception) { speak("Sir, flashlight failed.") }; waitingQuestion = true; restart(4000) }
 private fun cleanName(x: String): String { return x.lowercase().replace(Regex("[^a-z ]"), " ").replace(Regex(" +"), " ").trim() }
 private fun callContact(name: String) { val pm = getSystemService(android.os.PowerManager::class.java); pm.newWakeLock(268435466, "jarvis:call").acquire(10000); var num = name.filter { it.isDigit() }; if (num.length < 7) { val c = contentResolver.query(android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER, android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME), null, null, null); if (c != null) { while (c.moveToNext()) { if (cleanName(c.getString(1) ?: "").contains(cleanName(name))) { num = c.getString(0); break } } }; c?.close() }; if (num.length >= 7) { speak("Calling " + name + ", sir."); val self = Intent(this, MainActivity::class.java); self.addFlags(268435456); (JarvisAccess.instance ?: this).startActivity(self); android.os.Handler(mainLooper).postDelayed({ val tm = (JarvisAccess.instance ?: this).getSystemService(android.telecom.TelecomManager::class.java); try { tm.placeCall(android.net.Uri.parse("tel:" + num.filter { it.isDigit() || it == 43.toChar() }), android.os.Bundle()) } catch (e: Exception) { speak("Sir, I could not make that call.") } }, 1000) } else speak("Sir, contact " + name + " not found."); waitingQuestion = true; restart(4000) }
 private fun askBrain(rawQ: String) { val question = rawQ.replace(" execute", "").replace(" Execute", "").trim();
  val lowQ = question.lowercase(); if (lowQ.contains("time") || lowQ.contains("date")) { speak("It is " + java.text.SimpleDateFormat("hh:mm a, EEEE dd MMMM").format(java.util.Date()) + ", sir."); waitingQuestion = true; restart(4000); return }; runOnUiThread { if (::history.isInitialized) history.append(10.toChar().toString() + 10.toChar().toString() + "You: " + question); getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("history", history.text.toString()).apply() }
  if (lastAction == "flashlight" && (lowQ.contains("turn it") || lowQ.contains("switch it"))) { torch(lowQ); return }
  if (lowQ.contains("open") && (lowQ.contains("youtube") || lowQ.contains("you tube"))) { val i = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com")); i.setPackage("com.google.android.youtube"); i.addFlags(268435456); try { (JarvisAccess.instance ?: this).startActivity(i); speak("Opening YouTube, sir.") } catch (e: Exception) { speak("Sir, YouTube launch blocked.") }; waitingQuestion = true; restart(4000); return }
  if (lowQ.contains("call ")) { callContact(lowQ.substringAfter("call ").removePrefix("to ").trim()); return }
  val pkgs = mapOf("you tube" to "com.google.android.youtube", "youtube" to "com.google.android.youtube", "whatsapp" to "com.whatsapp", "chrome" to "com.android.chrome", "settings" to "com.android.settings", "gallery" to "com.coloros.gallery3d", "phone" to "com.google.android.dialer", "messages" to "com.google.android.apps.messaging", "camera" to "com.oplus.camera")
  if (lowQ.contains("open")) { var appName = lowQ.substringAfter("open").trim().replace("please", "").trim(); appName = appName.replace("ssnapchat", "snapchat").replace("snap chat", "snapchat").replace("insta gram", "instagram").replace("whats app", "whatsapp"); val launch = Intent(Intent.ACTION_MAIN); launch.addCategory(Intent.CATEGORY_LAUNCHER); val apps = packageManager.queryIntentActivities(launch, 0); val found = apps.firstOrNull { it.loadLabel(packageManager).toString().lowercase() == appName } ?: apps.firstOrNull { it.loadLabel(packageManager).toString().lowercase().contains(appName) && appName.length > 2 }; if (found != null) { val i = packageManager.getLaunchIntentForPackage(found.activityInfo.packageName); if (i != null) { i.addFlags(268435456); (JarvisAccess.instance ?: this).startActivity(i); speak("Opening " + found.loadLabel(packageManager).toString() + ", sir."); waitingQuestion = true; restart(4000); return } }; for ((name, pkg) in pkgs) if (lowQ.contains(name)) { val i = packageManager.getLaunchIntentForPackage(pkg); if (i != null) { i.addFlags(268435456); (JarvisAccess.instance ?: this).startActivity(i); speak("Opening " + name + ", sir.") } else speak("Sir, " + name + " app not found."); waitingQuestion = true; restart(4000); return } }
    if (lowQ.contains("flashlight")) { torch(lowQ); return }
  if (lowQ.contains("my name is") || lowQ.contains("remember")) { val old = getSharedPreferences("jarvis", MODE_PRIVATE).getString("memory", "") ?: ""; getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("memory", old + question + ". ").apply(); speak("Saved to memory, sir."); waitingQuestion = true; restart(4000); return }
  val key = getSharedPreferences("jarvis", MODE_PRIVATE).getString("key", "") ?: ""
  if (key.isEmpty()) { speak("Sir, paste and save your Gemini key first."); restart(2500); return }
  status.text = "Thinking, sir..."
  thread {
   try {
    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-lite-latest:generateContent")
    val conn = url.openConnection() as HttpURLConnection
    conn.requestMethod = "POST"
    conn.setRequestProperty("Content-Type", "application/json")
    conn.setRequestProperty("x-goog-api-key", key)
    conn.doOutput = true
    val prompt = "You are Jarvis. Be brutally honest, straightforward, respectful. Never sugarcoat, never people-please, never fake-validate. Correct sir directly when wrong, challenge assumptions, think critically, be realistic and practical. No generic motivation. Admit when you do not know. Keep answers under 70 words unless sir asks explain in detail. First sentence direct answer. Call him sir sometimes. Memory: " + (getSharedPreferences("jarvis", MODE_PRIVATE).getString("memory", "") ?: "") + " Question: " + question
    val body = JSONObject().put("generationConfig", JSONObject().put("maxOutputTokens", 220).put("temperature", 0.4)).put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
    OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
    val text = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().readText() else conn.errorStream.bufferedReader().readText()
    val answer = try {
     JSONObject(text).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
    } catch (e: Exception) { "Sir, I do not understand that. Please try again." }
    runOnUiThread { speak(answer.trim()); waitingQuestion = true; restart(6000) }
   } catch (e: Exception) {
    runOnUiThread { speak("Sir, I do not understand that. Please try again."); restart(3000) }
   }
  }
 }
 private fun listen() { JarvisService.paused = true
  if (jarvisSpeaking || tts.isSpeaking) { restart(500); return }
  if (!active) return
  try { val am = getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager; am.setStreamVolume(5, 0, 0); am.setStreamVolume(1, 0, 0) } catch (e: Exception) {}
  status.text = if (waitingQuestion) "Ask your question, sir..." else "Listening for Jarvis, sir..."
  try {
   rec?.destroy()
   rec = SpeechRecognizer.createSpeechRecognizer(this)
   rec?.setRecognitionListener(object : RecognitionListener {
    override fun onResults(r: Bundle?) {
     val alts = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf(); var heard = alts.firstOrNull { it.lowercase().contains("enosh") } ?: alts.firstOrNull() ?: ""; if (heard.lowercase().contains("call")) heard = heard.replace(Regex("(?i)anus|enough|inosh|enos"), "Enosh")
     val low = heard.lowercase(); try { history.append("\nHEARD " + heard); getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("history", history.text.toString()).apply() } catch (x: Exception) {}; if (tts.isSpeaking) { if (low.contains("stop") || low.contains("okay") || low.contains("ok") || low.contains("jarvis") || low.contains("wait")) { tts.stop(); status.text = "Stopped, sir."; waitingQuestion = true; restart(700) } else { restart(700) }; return }
     if (waitingQuestion && heard.trim().length < 3) { repeatCount++; if (repeatCount >= 2) { repeatCount = 0; waitingQuestion = false; restart(800) } else { speak("Sorry sir, I did not get that. What was the question?"); waitingQuestion = true; restart(3500) } } else if (waitingQuestion) { repeatCount = 0;
      waitingQuestion = false
      status.text = "You: $heard"
      if (low.contains("bye") || low.contains("goodbye") || low.contains("see you") || low.contains("sleep") || low.contains("stop") || low.contains("that is all") || low.contains("thats all")) { waitingQuestion = false; JarvisService.paused = false; speak("Goodbye, sir. Call Jarvis when you need me."); restart(4000) } else askBrain(heard)
     } else if (low.contains("jarvis")) {
      val after = heard.substringAfter("Jarvis", "").substringAfter("jarvis", "").trim()
      if (after.length > 3) { askBrain(after) }
      else { waitingQuestion = true; speak("Yes, sir?"); restart(400) }
     } else if (heard.trim().length > 3) { status.text = "You: $heard"; askBrain(heard) } else restart(600)
    }
    override fun onError(e: Int) { try { history.append("\nERR " + e); getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("history", history.text.toString()).apply() } catch (x: Exception) {}; restart(350) }
    override fun onReadyForSpeech(p: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(v: Float) {}
    override fun onBufferReceived(v: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(p: Bundle?) { val t = p?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return; val low = t.lowercase(); if (!executeFired && waitingQuestion && low.contains("execute")) { val q = t.substringBefore("execute").substringBefore("Execute").trim(); if (q.length > 3) { executeFired = true; waitingQuestion = false; status.text = "Executing, sir."; try { rec?.stopListening() } catch (e: Exception) {}; askBrain(q) } } }
    override fun onEvent(t: Int, p: Bundle?) {}
   })
   val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN"); i.putExtra("android.speech.extra.BIASING_STRINGS", contactNames()); i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
   i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    i.putExtra("android.speech.extra.SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS", 700L)
    i.putExtra("android.speech.extra.SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS", 700L)
    i.putExtra("android.speech.extra.SPEECH_INPUT_MINIMUM_LENGTH_MILLIS", 0L)
    if (jarvisSpeaking || tts.isSpeaking) { android.os.Handler(mainLooper).postDelayed({ restart(300) }, 1000); return }; stopWakeThread(); val am = getSystemService(android.media.AudioManager::class.java); am.adjustStreamVolume(3, -100, 0); executeFired = false; rec?.startListening(i); android.os.Handler(mainLooper).postDelayed({ am.adjustStreamVolume(3, 100, 0) }, 600)
  } catch (e: Exception) { status.text = "Tap Start Listening, sir" }
 }
 override fun onDestroy() { JarvisService.paused = false; active = false; rec?.destroy(); tts.shutdown(); super.onDestroy() }
}
