package com.example.financetrackercompose.utils

import android.util.Log

enum class Level { SEVERE, WARNING, INFO }

class AndroidLogger(private val tag: String) {

    fun log(level: Level, msg: String, e: Throwable? = null) {
        runCatching {
            when (level) {
                Level.SEVERE -> Log.e(tag, msg, e)
                Level.WARNING -> Log.w(tag, msg, e)
                Level.INFO -> Log.i(tag, msg, e)
            }
        }
    }

    fun severe(msg: String) {
        runCatching { Log.e(tag, msg) }
    }

    fun warning(msg: String) {
        runCatching { Log.w(tag, msg) }
    }

    companion object {
        fun getLogger(name: String): AndroidLogger = AndroidLogger(name)
    }
}