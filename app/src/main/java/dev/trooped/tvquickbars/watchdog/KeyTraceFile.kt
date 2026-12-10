package dev.trooped.tvquickbars.watchdog

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Copy of the QBKEY trace in a file, because the Shield's main logcat ring (256 KiB)
 * keeps only ~5 minutes. Read with:
 *   adb shell cat /sdcard/Android/data/dev.trooped.tvquickbars/files/qbkey.log.1 \
 *                 /sdcard/Android/data/dev.trooped.tvquickbars/files/qbkey.log
 */
object KeyTraceFile {
    /** Rotate to qbkey.log.1 past this size; at most 2 files on disk. */
    private const val MAX_BYTES = 512L * 1024
    private const val NAME = "qbkey.log"

    private val writer = Executors.newSingleThreadExecutor()
    private val stamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    fun append(context: Context, line: String) {
        val dir = context.applicationContext.getExternalFilesDir(null) ?: return
        val text = "${stamp.format(Date())} pid=${android.os.Process.myPid()} $line\n"
        writer.execute {
            try {
                val file = File(dir, NAME)
                if (file.length() > MAX_BYTES) file.renameTo(File(dir, "$NAME.1"))
                file.appendText(text)
            } catch (_: Throwable) {
            }
        }
    }
}
