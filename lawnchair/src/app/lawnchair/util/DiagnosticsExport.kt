/*
 * LauncherDX: saves the launcher's diagnostic log to the Downloads folder, so it can be sent or
 * read without a computer (the journal itself lives in an app-private folder).
 */
package app.lawnchair.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.android.launcher3.BuildConfig
import com.android.launcher3.Launcher
import com.android.launcher3.util.RemovalJournal
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticsExport {

    /** Where the log ended up: a readable description, or null if it could not be saved. */
    data class Result(val location: String?)

    /**
     * Writes the removal journal, a fresh widget audit and this app's recent system log to
     * Downloads. Call from the main thread (the audit reads views); the actual file work is quick.
     */
    fun save(context: Context): Result {
        // Take a fresh look at the widgets first, so the file shows the state right now.
        Launcher.ACTIVITY_TRACKER.getCreatedContext<Launcher>()?.workspace
            ?.auditWidgetViews("log saved from About", true)

        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val name = "launcherdx-log-$stamp.txt"
        val body = buildString {
            appendLine("LauncherDX log saved $stamp")
            appendLine("version=${BuildConfig.VERSION_DISPLAY_NAME} commit=${BuildConfig.COMMIT_HASH}")
            appendLine(
                "device=${Build.MANUFACTURER} ${Build.MODEL} android=${Build.VERSION.RELEASE} " +
                    "(sdk ${Build.VERSION.SDK_INT})",
            )
            appendLine()
            appendLine("===== Journal (removals, widget loads and audits) =====")
            appendLine(RemovalJournal.readAll(context))
            appendLine()
            appendLine("===== Recent system log for this app =====")
            appendLine(recentLogcat())
        }

        return try {
            Result(write(context, name, body))
        } catch (e: Exception) {
            Result(null)
        }
    }

    private fun recentLogcat(): String = try {
        // An app can only read its own process' log, which is all that is wanted here.
        val process = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "3000"))
        val text = process.inputStream.bufferedReader().use { it.readText() }
        process.destroy()
        text
    } catch (e: Exception) {
        "(system log unavailable: $e)"
    }

    private fun write(context: Context, name: String, body: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                values,
            ) ?: error("Downloads refused the file")
            context.contentResolver.openOutputStream(uri)?.use { it.write(body.toByteArray()) }
                ?: error("Could not open the file")
            return "Downloads/$name"
        }
        // Android 8/9: no app-scoped access to Downloads without a permission; keep it in the
        // app's own external folder instead.
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        File(dir, name).writeText(body)
        return File(dir, name).absolutePath
    }
}
