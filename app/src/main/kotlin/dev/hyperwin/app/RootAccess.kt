package dev.hyperwin.app

import android.app.Activity
import java.util.concurrent.TimeUnit

/**
 * Minimal root-capability probe. The only command executed is `id`; no system files or settings
 * are changed. KernelSU / KernelSU Next will show its normal superuser authorization prompt.
 */
object RootAccess {
    data class Probe(val granted: Boolean, val output: String)

    fun check(activity: Activity, onComplete: (Probe) -> Unit) {
        Thread {
            val result = probe()
            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) onComplete(result)
            }
        }.start()
    }

    private fun probe(): Probe = try {
        val process = ProcessBuilder("su", "-c", "id")
            .redirectErrorStream(true)
            .start()

        if (!process.waitFor(8, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            Probe(false, "The su request timed out.")
        } else {
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val isRoot = process.exitValue() == 0 &&
                Regex("""uid=0(?:\\(|\\s)""").containsMatchIn(output)
            Probe(isRoot, output.ifEmpty { "su exited with code ${process.exitValue()}." })
        }
    } catch (error: Exception) {
        Probe(false, error.message ?: error.javaClass.simpleName)
    }
}
