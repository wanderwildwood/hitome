/*
 * From SleepKit (https://github.com/gezimos/SleepKit), whose MIT licence asks that this stays with it:
 *
 * MIT License
 *
 * Copyright (c) 2026 KompaktOS contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.wanderwildwood.hitome

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri

/**
 * KompaktOS's sleep screen. Copy this file into your own app as it is.
 *
 * The user picks your app in Kompakt Sleep (Kompakt app, Display, Sleep screen, then Dynamic,
 * Screen). Your picture shows only while [isSelected] is true; at other times [push] throws a
 * SecurityException. Call both from a background thread.
 */
object SleepScreenApi {
    private val IMAGE: Uri = Uri.parse("content://com.kompakt.sleepscreen/image")

    /** The screen's size. Make your picture exactly this size, portrait. */
    const val WIDTH = 480
    const val HEIGHT = 800

    /** True while this app's picture is the sleep screen: picked, the Dynamic switch on, nothing pausing it. */
    fun isSelected(c: Context): Boolean = try {
        c.contentResolver.query(IMAGE, null, null, null, null)?.use {
            it.moveToFirst() && it.getInt(it.getColumnIndexOrThrow("selected")) == 1
        } ?: false
    } catch (t: Throwable) {
        false    // not KompaktOS, or a version without the API
    }

    /**
     * Sends a picture. It shows right away if the phone is locked, otherwise at the next lock.
     * If a newer picture arrives first, this one is skipped. The same picture twice is ignored.
     */
    fun push(c: Context, picture: Bitmap) {
        c.contentResolver.openOutputStream(IMAGE, "w")!!.use {
            picture.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
