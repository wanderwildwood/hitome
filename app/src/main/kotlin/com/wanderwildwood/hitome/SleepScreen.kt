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
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.Log
import android.util.TypedValue
import androidx.core.graphics.PathParser
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors

/**
 * The picture KompaktOS keeps on the screen while the phone sleeps: the date and time, and under them the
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

    /** KompaktOS's own page for its sleep screen, where Glance is picked; null where there is none. */
    fun settings(context: Context): Intent? = Intent("com.kompakt.sleepscreen.action.SETTINGS")
        .setPackage("com.kompakt.sleep")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        .takeIf { it.resolveActivity(context.packageManager) != null }

    /** Something the picture shows has changed. From the main thread. */
    fun changed(context: Context) {
        val app = context.applicationContext
        waiting?.let { main.removeCallbacks(it) }
        waiting = Runnable { waiting = null; send(app, "changed") }.also { main.postDelayed(it, SETTLE_MS) }
    }

    /** The lines as last read, so that a new minute alone does not ask every app again. On [worker]. */
    private var last: Read? = null

    private class Read(val sections: List<Glance.Section>, val sky: Drawing?, val at: Long)

    /**
     * A new minute: the time alone is new, the lines are the ones already read. Once an hour they
     * are read again, and Sky is asked for new weather and waited for (up to twenty seconds, beside
     * the clock and not in its way): an app nobody waits for gets no network while the phone sleeps.
     */
    fun tick(context: Context, done: () -> Unit) {
        val app = context.applicationContext
        worker.execute {
            val hour = last.let { it == null || ClockReceiver.hourTurned(it.at, System.currentTimeMillis()) }
            send(app, if (hour) "hour" else "minute", again = hour) {
                if (!hour || last == null) return@send done()
                Thread {
                    val fresh = runCatching { app.contentResolver.call(Glance.uri(Glance.SKY), "refresh", null, null) }.isSuccess
                    if (fresh) send(app, "weather", done = done) else done()
                }.start()
            }
        }
    }

    /**
     * Makes the picture and sends it, if Glance is the sleep screen; [done] is called either way.
     * [again]: the apps are asked for their lines anew.
     */
    fun send(context: Context, why: String, again: Boolean = true, done: () -> Unit = {}) {
        val app = context.applicationContext
        worker.execute {
            try {
                val picked = SleepScreenApi.isSelected(app)
                ClockReceiver.schedule(app, picked)
                if (picked) {
                    val read = last?.takeIf { !again } ?: readNow(app).also { last = it }
                    SleepScreenApi.push(app, draw(app, read.sections, read.sky).bitmap)
                    Log.i(TAG, "sent ($why), ${read.sections.size} sections, drawing ${if (read.sky != null) "yes" else "no"}")
                } else {
                    last = null
                }
            } catch (t: Throwable) {
                Log.w(TAG, "not sent ($why): $t")
            } finally {
                done()
            }
        }
    }

    /**
     * The lines, with Memo's pinned notes grown into the room the others leave: as many more of
     * their items as still fit whole.
     */
    private fun readNow(context: Context): Read {
        val sections = Glance.readAll(context)
        val sky = Drawing.ofSky(context)
        fun read(s: List<Glance.Section>) = Read(s, sky, System.currentTimeMillis())
        if (sections.none { it.packageName == Glance.NOTES }) return read(sections)
        // An item may take two lines, so fewer are asked for until all of it fits.
        var extra = draw(context, sections, sky).spare
        while (extra > 0) {
            val more = Glance.readNotes(context, extra) ?: break
            val grown = sections.map { if (it.packageName == Glance.NOTES) it.copy(lines = more.lines) else it }
            if (!draw(context, grown, sky).cut) return read(grown)
            extra--
        }
        return read(sections)
    }

    /** The picture; whether something did not fit ([cut]); and if all did, how many more lines would ([spare]). */
    class Drawn(val bitmap: Bitmap, val cut: Boolean, val spare: Int)

    fun draw(context: Context, sections: List<Glance.Section>, sky: Drawing?, now: LocalDateTime = LocalDateTime.now()): Drawn {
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
        fun block(text: CharSequence, paint: TextPaint, most: Int, width: Int = WIDTH) = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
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

        // The weather with Sky's own drawing of it: beside it the temperature large, then the high and
        // low, and under them the sky in words.
        val side = (64 * context.resources.displayMetrics.density).toInt()
        val beside = side + 2 * gap
        fun weather(row: Row): Pair<StaticLayout, StaticLayout?> {
            val (words, range) = skyParts(row.text)
            val top = SpannableStringBuilder(row.lead.orEmpty())
            top.setSpan(StyleSpan(Typeface.BOLD), 0, top.length, 0)
            top.setSpan(RelativeSizeSpan(1.8f), 0, top.length, 0)
            range?.let { top.append("  ").append(it.replace(" / ", "\u00a0/\u00a0")) }
            return block(top, body, 1, WIDTH - beside) to words?.let { block(it, body, 2, WIDTH - beside) }
        }

        // The date at the left and the time at the right, as large, on one line and one baseline. Both
        // shrink together if a long date or a large text size would bring them into each other.
        fun said(skeleton: String) = now.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
        val day = said("EEEMMMd")
        val time = said(if (DateFormat.is24HourFormat(context)) "Hm" else "hm")
        val dayPaint = paint(25f)
        val timePaint = paint(25f, bold = true)
        val wide = dayPaint.measureText(day) + 2 * gap + timePaint.measureText(time)
        if (wide > WIDTH) for (p in listOf(dayPaint, timePaint)) p.textSize *= WIDTH / wide
        val metrics = timePaint.fontMetricsInt
        val baseline = (y - metrics.ascent).toFloat()
        canvas.drawText(day, LEFT.toFloat(), baseline, dayPaint)
        canvas.drawText(time, LEFT + WIDTH - timePaint.measureText(time), baseline, timePaint)
        y += metrics.descent - metrics.ascent + gap

        // What there is room for, whole lines only; the rest is counted, never cut in half. A
        // heading goes only with at least one line under it.
        val room = SleepScreenApi.HEIGHT - BOTTOM
        val more = block("+9", body, 1).height
        val rows = rows(sections) { name(context, it) }
        var cut = false
        for ((i, row) in rows.withIndex()) {
            val top = row.heading?.let(::head)
            val b = line(row)
            val w = if (sky != null && row.sky) weather(row) else null
            val tall = if (w == null) b.height else maxOf(side, w.first.height + (w.second?.height ?: 0))
            val height = (if (top != null) 2 * gap + top.height + gap else 0) + tall
            if (y + height + (if (i == rows.lastIndex) 0 else gap + more) > room) {
                put(block("+${rows.drop(i).sumOf { it.counts }}", body, 1))
                cut = true
                break
            }
            if (top != null) { y += 2 * gap; putHead(top) }
            if (w == null) { put(b); continue }
            sky?.draw(canvas, LEFT - side / 16f, y + (tall - side) / 2f, side.toFloat(), ink, if (night) Color.BLACK else Color.WHITE)
            var from = y + (tall - w.first.height - (w.second?.height ?: 0)) / 2f
            for (part in listOfNotNull(w.first, w.second)) {
                canvas.save()
                canvas.translate((LEFT + beside).toFloat(), from)
                part.draw(canvas)
                canvas.restore()
                from += part.height
            }
            y += tall + gap
        }
        return Drawn(bitmap, cut, if (cut) 0 else (room - y + gap).coerceAtLeast(0) / (more + gap))
    }

    /** One line of the picture. [heading]: on the first line of each app. [counts]: how many things it stands for. [sky]: the weather now, which Sky has a drawing of. */
    data class Row(val heading: String?, val lead: String?, val text: String, val bold: Boolean, val counts: Int, val sky: Boolean = false)

    /** Sky's first line, "Partly cloudy · 49° / 41°", as the words and the high and low; either may be missing. */
    fun skyParts(text: String): Pair<String?, String?> {
        val parts = text.split(" · ").map { it.trim() }.filter { it.isNotEmpty() }
        val range = parts.lastOrNull()?.takeIf { '°' in it }
        return parts.dropLast(if (range == null) 0 else 1).joinToString(" · ").ifEmpty { null } to range
    }

    /** Every line under its section's own heading, or else the name of its app ([name]). */
    fun rows(sections: List<Glance.Section>, name: (Glance.Section) -> String?): List<Row> = sections.flatMap { s ->
        s.lines.mapIndexed { i, line ->
            Row(if (i == 0) s.heading ?: name(s) else null, line.lead, line.text, line.bold, if (line.more > 0) line.more else 1,
                sky = i == 0 && line.lead != null && s.packageName == Glance.SKY)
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
 * The clock on the sleep screen: a new picture each minute, exact, or it would be up to nine
 * minutes late while the phone sleeps. No alarm is set while Glance is not the sleep screen.
 */
class ClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        SleepScreen.tick(context) { pending.finish() }
    }

    companion object {
        fun schedule(context: Context, on: Boolean) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val wake = PendingIntent.getBroadcast(
                context, 0, Intent(context, ClockReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            if (!on) return alarms.cancel(wake)
            val at = next(System.currentTimeMillis())
            if (alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, wake)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, wake)
            }
        }

        /** The start of the next minute. */
        fun next(now: Long): Long = (now / 60_000 + 1) * 60_000

        /** Whether the hour has turned since [read]: a minute past it, when what ended on the hour is over. */
        fun hourTurned(read: Long, now: Long): Boolean = (now - 60_000) / 3_600_000 != (read - 60_000) / 3_600_000
    }
}

/** A drawing in lines on a grid of 48, as Sky hands over its picture of the weather now. */
class Drawing(private val paths: Array<String>, private val filled: BooleanArray) {
    /** [filled] parts hide what is behind them: their inside is [paper]. */
    fun draw(canvas: Canvas, x: Float, y: Float, side: Float, ink: Int, paper: Int) {
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = 3.4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val inside = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paper }
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(side / GRID, side / GRID)
        paths.forEachIndexed { i, data ->
            // A path that cannot be read is left out; the words beside it still say the weather.
            val path = runCatching { PathParser.createPathFromPathData(data) }.getOrNull() ?: return@forEachIndexed
            if (filled.getOrElse(i) { false }) canvas.drawPath(path, inside)
            canvas.drawPath(path, line)
        }
        canvas.restore()
    }

    companion object {
        private const val GRID = 48f

        /** Null when Sky is not there, too old to have one, or has no weather: then the lines stay words. */
        fun ofSky(context: Context): Drawing? = runCatching {
            val b = context.contentResolver.call(Glance.uri(Glance.SKY), "drawing", null, null) ?: return null
            val paths = b.getStringArray("paths")?.takeIf { it.isNotEmpty() && it.size <= 8 } ?: return null
            Drawing(paths, b.getBooleanArray("filled") ?: BooleanArray(paths.size))
        }.getOrNull()
    }
}
