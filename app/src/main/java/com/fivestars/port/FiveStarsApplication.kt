package com.fivestars.port

import android.app.Application
import android.os.Build
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Captures early process failures, including failures before MainActivity is created.
 * Reports are written to filesDir/diagnostics/last_crash.txt and Android logcat.
 */
class FiveStarsApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        Log.i(TAG, "PROCESS_START package=$packageName sdk=${Build.VERSION.SDK_INT} " +
            "release=${Build.VERSION.RELEASE} abis=${Build.SUPPORTED_ABIS.joinToString()}")

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val dir = File(filesDir, "diagnostics")
                if (dir.exists() || dir.mkdirs()) {
                    val writer = StringWriter()
                    error.printStackTrace(PrintWriter(writer))
                    File(dir, "last_crash.txt").writeText(
                        "Five Stars Port startup/runtime crash\n" +
                            "package=$packageName\n" +
                            "sdk=${Build.VERSION.SDK_INT}\n" +
                            "thread=${thread.name}\n\n" +
                            writer.toString(),
                        Charsets.UTF_8
                    )
                }
            }.onFailure { Log.e(TAG, "Could not persist crash report", it) }

            Log.e(TAG, "UNCAUGHT_EXCEPTION thread=${thread.name}", error)
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    companion object {
        private const val TAG = "FiveStarsStartup"
    }
}
