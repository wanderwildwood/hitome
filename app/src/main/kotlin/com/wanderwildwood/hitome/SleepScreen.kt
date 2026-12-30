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
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.format.DateFormat
import android.text.style.StyleSpan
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
        fun block(text: CharSequence, paint: TextPaint, most: Int) = StaticLayout.Builder.obtain(text, 0, text.length, paint, WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(most).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build()

        val body = paint(16f)
        val strong = paint(16f, bold = true)
        val heading = paint(13f, bold = true)
        val gap = (body.textSize * 0.4f).toInt()
        var y = TOP
        fun put(b: StaticLayout) {
            canvas.save()
            canvas.translate(LEFT.toFloat(), y.toFloat())
            b.draw(canvas)
            canvas.restore()
            y += b.height + gap
        }

        // A heading as KompaktOS's own screens have it: small bold capitals, then dashes to the right edge.
        val locale = Locale.getDefault()
        fun head(text: String) = block(text.uppercase(locale), heading, 1)
        fun putHead(b: StaticLayout) {
            dashes(canvas, LEFT + b.getLineWidth(0) + 2 * gap, y + b.height / 2f, ink)
            put(b)
        }
        fun line(row: Row): StaticLayout {
            val text = SpannableStringBuilder()
            // A time or a day stands out; a bullet does not. "49° / 41°" stays on one line.
            row.lead?.let { text.append(it, if (it.any(Char::isLetterOrDigit)) StyleSpan(Typeface.BOLD) else StyleSpan(Typeface.NORMAL), 0).append(' ') }
            return block(text.append(row.text.replace(" / ", "\u00a0/\u00a0")), if (row.bold) strong else body, 2)
        }

        putHead(head(day.format(DateTimeFormatter.ofPattern("EEEE", locale))))
        val date = day.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMd"), locale))
        // The date on one line, however long the month and however large the phone's text.
        put(block(date, paint(34f, bold = true).apply { val w = measureText(date); if (w > WIDTH) textSize *= WIDTH / w - 0.01f }, 1))

        // What there is room for, whole lines only; the rest is counted, never cut in half. A
        // heading goes only with at least one line under it.
        val room = SleepScreenApi.HEIGHT - BOTTOM
        val more = block("+9", body, 1).height
        val rows = rows(sections) { name(context, it) }
        for ((i, row) in rows.withIndex()) {
            val top = row.heading?.let(::head)
            val b = line(row)
            val height = (if (top != null) 2 * gap + top.height + gap else 0) + b.height
            if (y + height + (if (i == rows.lastIndex) 0 else gap + more) > room) {
                put(block("+${rows.drop(i).sumOf { it.counts }}", body, 1))
                break
            }
            if (top != null) { y += 2 * gap; putHead(top) }
            put(b)
        }
        return bitmap
    }

    /** One line of the picture. [heading]: on the first line of each app. [counts]: how many things it stands for. */
    data class Row(val heading: String?, val lead: String?, val text: String, val bold: Boolean, val counts: Int)

    /** Every line under its section's own heading, or else the name of its app ([name]). */
    fun rows(sections: List<Glance.Section>, name: (Glance.Section) -> String?): List<Row> = sections.flatMap { s ->
        s.lines.mapIndexed { i, line ->
            Row(if (i == 0) s.heading ?: name(s) else null, line.lead, line.text, line.bold, if (line.more > 0) line.more else 1)
        }
    }

    /** Today for the events, whichever calendar they came from; else the app as the phone names it. */
    private fun name(context: Context, s: Glance.Section): String? {
        if (s.key == Glance.CALENDAR) return context.getString(R.string.today_heading)
        val pm = context.packageManager
        return runCatching { pm.getApplicationLabel(pm.getApplicationInfo(s.packageName, 0)).toString() }.getOrNull()
    }

    private fun dashes(canvas: Canvas, from: Float, middle: Float, ink: Int) {
        val p = Paint().apply { color = ink }
        val y = middle.toInt() - 1f
        var x = from.toInt().toFloat()
        while (x + 4f <= LEFT + WIDTH) { canvas.drawRect(x, y, x + 4f, y + 2f, p); x += 8f }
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
