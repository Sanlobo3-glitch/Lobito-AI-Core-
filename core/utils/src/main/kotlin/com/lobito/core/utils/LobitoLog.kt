package com.lobito.core.utils

import android.util.Log

object LobitoLog {
    private const val TAG_DEFAULT = "LOBITO_AI"

    fun d(tag: String, msg: String) { Log.d(tag, "🔍 $msg") }
    fun i(tag: String, msg: String) { Log.i(tag, "🐺 $msg") }
    fun w(tag: String, msg: String) { Log.w(tag, "⚠️ $msg") }
    fun e(tag: String, msg: String, tr: Throwable? = null) { Log.e(tag, "❌ $msg", tr) }
}
