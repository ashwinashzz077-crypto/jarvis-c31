package com.jarvis.c31
import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*
class JarvisCoreView(c: Context) : View(c) {
 var state = 0
 private var t = 0f
 private val p = Paint(Paint.ANTI_ALIAS_FLAG)
 init { post(object : Runnable { override fun run() { t += 0.035f; invalidate(); postDelayed(this, 33) } }) }
 override fun onDraw(cv: Canvas) {
  val cx = width / 2f; val cy = height / 2f
  val col = intArrayOf(Color.CYAN, Color.rgb(0,140,255), Color.rgb(160,80,255), Color.rgb(0,255,170), Color.RED)[state]
  p.style = Paint.Style.STROKE
  p.color = Color.argb(28, 0, 220, 255); p.strokeWidth = 1f
  var gx = 0f; while (gx < width) { cv.drawLine(gx, 0f, gx, height.toFloat(), p); gx += 42f }
  var gy = 0f; while (gy < height) { cv.drawLine(0f, gy, width.toFloat(), gy, p); gy += 42f }
  val scan = (t * 90f) % height; p.color = Color.argb(70, 0, 255, 255); cv.drawLine(0f, scan, width.toFloat(), scan, p)
  val morph = 1f + sin(t * (2f + state)).toFloat() * (0.04f + state * 0.025f)
  for (i in 5 downTo 1) { p.color = Color.argb(14 * i, Color.red(col), Color.green(col), Color.blue(col)); p.strokeWidth = 18f; cv.drawCircle(cx, cy, 92f * morph + i * 16f, p) }
  for (r in 0..2) { p.color = Color.argb(180 - r * 45, Color.red(col), Color.green(col), Color.blue(col)); p.strokeWidth = 4f - r; val rad = (105f + r * 28f) * morph + if (state == 1) sin(t * 4f + r).toFloat() * 10f else 0f; cv.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), (t * (40f + r * 25f) * if (r % 2 == 0) 1 else -1) % 360f, 250f, false, p) }
  for (i in 0 until 42) { val a = i * 6.283f / 42f + t * 0.35f; val form = min(1f, t / 2.5f); val rad = (150f + sin(t * 3f + i).toFloat() * 14f) * form + 260f * (1f - form); val x = cx + cos(a) * rad; val y = cy + sin(a) * rad * 0.72f; p.style = Paint.Style.FILL; p.color = Color.argb(170, Color.red(col), Color.green(col), Color.blue(col)); cv.drawCircle(x, y, 3.5f, p); if (state == 2 && i % 3 == 0) { p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = Color.argb(80, Color.red(col), Color.green(col), Color.blue(col)); cv.drawLine(cx, cy, x, y, p) } }
  p.style = Paint.Style.FILL; p.color = Color.argb(55, Color.red(col), Color.green(col), Color.blue(col)); cv.drawCircle(cx, cy, 78f * morph, p)
  p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = col; cv.drawCircle(cx, cy, 62f * morph, p)
  for (i in -8..8) { val amp = (18f + abs(sin(t * 6f + i * 0.8f)).toFloat() * (if (state == 0) 12f else 42f)); p.strokeWidth = 4f; cv.drawLine(cx + i * 9f, cy - amp / 2f, cx + i * 9f, cy + amp / 2f, p) }
  p.textSize = 22f; p.style = Paint.Style.FILL
  for (i in 0 until 5) { p.color = Color.argb(120, 0, 255, 255); cv.drawText(if (i % 2 == 0) "1010" else "SYS", 18f, ((t * 55f + i * 72f) % height), p); cv.drawText(">>", width - 62f, ((t * 70f + i * 64f) % height), p) }
  if (state == 3 || state == 2) { p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.color = Color.argb(190, Color.red(col), Color.green(col), Color.blue(col)); cv.drawLine(cx, cy, width - 30f, cy - 90f, p) }
  if (state == 2) { val sx = (t * 180f) % width; p.style = Paint.Style.FILL; p.color = Color.argb(55, 255, 255, 255); cv.drawRect(sx, 0f, sx + 55f, height.toFloat(), p) }
  val names = arrayOf("MIC", "BRAIN", "CHAT", "HISTORY")
  for (i in names.indices) { val x = 24f + i * (width - 48f) / 4f; val active = (state == 1 && i == 0) || (state == 2 && i == 1) || (state == 3 && i == 2); p.style = Paint.Style.STROKE; p.strokeWidth = if (active) 4f else 2f; p.color = if (active) col else Color.argb(110, 0, 220, 255); cv.drawRoundRect(RectF(x, height - 58f, x + (width - 70f) / 4f, height - 14f), 14f, 14f, p); p.style = Paint.Style.FILL; p.textSize = 20f; p.color = if (active) col else Color.argb(150, 0, 220, 255); cv.drawText(names[i], x + 12f, height - 28f, p) }
 }
}
