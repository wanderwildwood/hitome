package com.wanderwildwood.hitome

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.format.DateFormat
import android.util.Log
import android.util.TypedValue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.Executors

/**
 * The picture KompaktOS keeps on the screen while the phone sleeps: the date, and under it the
 * same lines the lock screen's panel shows, from the same apps, with the same switches and in
 * the same order ([Glance.readAll]). Other apps' notifications are not part of it: the picture
 * stands for hours, and a count on it would soon be wrong.
 *
 * Only KompaktOS 1.4 or later has such a picture to give, and only while Glance is the one
 * picked in its settings; anywhere else [send] finds it is not picked and does nothing.
 */
object SleepScreen {
    private const val TAG = "HitomeSleep"
    private const val LEFT = 40
    private const val TOP = 64
    private const val BOTTOM = 40
    private const val WIDTH = SleepScreenApi.WIDTH - 2 * LEFT

    /** Several apps often say at once that their lines changed: one picture for them all. */
    private const val SETTLE_MS = 3_000L

    /** One at a time, so an older picture never lands after a newer one. */
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "sleep-screen").apply { isDaemon = true } }
    private val main = Handler(Looper.getMainLooper())
    private var waiting: Runnable? = null

    /** Something the picture shows has changed. From the main thread. */
    fun changed(context: Context) {
        val app = context.applicationContext
        waiting?.let { main.removeCallbacks(it) }
        waiting = Runnable { waiting = null; send(app, "changed") }.also { main.postDelayed(it, SETTLE_MS) }
    }

    /** Makes the picture and sends it, if Glance is the sleep screen; [done] is called either way. */
    fun send(context: Context, why: String, done: () -> Unit = {}) {
        val app = context.applicationContext
        worker.execute {
            try {
                val picked = SleepScreenApi.isSelected(app)
                HourReceiver.schedule(app, picked)
                if (picked) {
                    val sections = Glance.readAll(app)
                    SleepScreenApi.push(app, draw(app, sections))
                    Log.i(TAG, "sent ($why), ${sections.size} sections")
                }
            } catch (t: Throwable) {
                Log.w(TAG, "not sent ($why): $t")
            } finally {
                done()
            }
        }
    }

    fun draw(context: Context, sections: List<Glance.Section>, day: LocalDate = LocalDate.now()): Bitmap {
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val ink = if (night) Color.WHITE else Color.BLACK
        val bitmap = Bitmap.createBitmap(SleepScreenApi.WIDTH, SleepScreenApi.HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(if (night) Color.BLACK else Color.WHITE)

        fun paint(sp: Float, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, context.resources.displayMetrics)
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        fun block(text: String, paint: TextPaint, most: Int) = StaticLayout.Builder.obtain(text, 0, text.length, paint, WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(most).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build()

        val body = paint(17f)
        val strong = paint(17f, bold = true)
        val gap = (body.textSize * 0.45f).toInt()
        var y = TOP
        fun put(text: String, paint: TextPaint, most: Int) {
            val b = block(text, paint, most)
            canvas.save()
            canvas.translate(LEFT.toFloat(), y.toFloat())
            b.draw(canvas)
            canvas.restore()
            y += b.height + gap
        }

        val locale = Locale.getDefault()
        put(day.format(DateTimeFormatter.ofPattern("EEEE", locale)), body, 1)
        val date = day.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMd"), locale))
        // The date on one line, however long the month and however large the phone's text.
        put(date, paint(32f).apply { val w = measureText(date); if (w > WIDTH) textSize *= WIDTH / w }, 1)

        // What there is room for, whole lines only; the rest is counted, never cut in half.
        val room = SleepScreenApi.HEIGHT - BOTTOM
        val more = block("+9", body, 1).height
        val rows = rows(sections)
        for ((i, row) in rows.withIndex()) {
            val paint = if (row.bold) strong else body
            val rule = if (row.first) 2 * gap + 2 else 0
            val height = block(row.text, paint, 2).height
            val last = i == rows.lastIndex
            if (y + rule + height + (if (last) 0 else gap + more) > room) {
                val left = rows.drop(i).sumOf { it.counts }
                if (left > 0) put("+$left", body, 1)
                break
            }
            if (row.first) { y += gap; dots(canvas, y, ink); y += 2 + gap }
            put(row.text, paint, 2)
        }
        return bitmap
    }

    /** One line of the picture; [first] of its app has the dotted rule over it. [counts]: how many things it stands for. */
    data class Row(val text: String, val bold: Boolean, val first: Boolean, val counts: Int)

    fun rows(sections: List<Glance.Section>): List<Row> = sections.flatMap { s ->
        val heading = s.heading?.let { listOf(Row(it, bold = true, first = true, counts = 0)) }.orEmpty()
        heading + s.lines.mapIndexed { i, line ->
            Row(listOfNotNull(line.lead, line.text).joinToString(" "), line.bold, first = heading.isEmpty() && i == 0, counts = if (line.more > 0) line.more else 1)
        }
    }

    private fun dots(canvas: Canvas, y: Int, ink: Int) {
        val p = Paint().apply { color = ink }
        for (x in LEFT until LEFT + WIDTH step 6) canvas.drawRect(x.toFloat(), y.toFloat(), x + 2f, y + 2f, p)
    }
}

/** KompaktOS says when: Glance was picked, the phone was unlocked, or what the sleep screen shows has changed. */
class SleepReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        SleepScreen.send(context, intent.action.orEmpty().substringAfterLast('.')) { pending.finish() }
    }
}

/**
 * A new look each hour while the phone sleeps, for an event that is over, the weather, and the
 * new day a little after midnight. Not exact, so the phone wakes for it when it suits; the same
 * picture again is not drawn again. No alarm is set while Glance is not the sleep screen.
 */
class HourReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        SleepScreen.send(context, "hour") { pending.finish() }
    }

    companion object {
        fun schedule(context: Context, on: Boolean) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val wake = PendingIntent.getBroadcast(
                context, 0, Intent(context, HourReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            if (!on) return alarms.cancel(wake)
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), wake)
        }

        /** One minute past the next hour. */
        fun next(now: LocalDateTime): LocalDateTime = now.truncatedTo(ChronoUnit.HOURS).plusHours(1).plusMinutes(1)
    }
}
