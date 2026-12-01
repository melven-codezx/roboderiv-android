package com.roboderiv

import android.app.AlertDialog
import android.content.Context
import android.os.Process
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Apanha crashes não tratados: guarda a stack em files/crash.txt e mostra-a
 * num diálogo na próxima abertura (para diagnóstico remoto).
 */
object CrashCatcher {

    fun instalar(ctx: Context) {
        val f = File(ctx.filesDir, "crash.txt")
        val anterior = if (f.exists()) f.readText().take(3000) else ""

        Thread.setDefaultUncaughtExceptionHandler { _, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                File(ctx.filesDir, "crash.txt").writeText(sw.toString().take(6000))
            } catch (_: Exception) {
            }
            Process.killProcess(Process.myPid())
        }

        if (anterior.isNotBlank()) {
            f.delete()
            try {
                AlertDialog.Builder(ctx)
                    .setTitle("Diagnóstico — erro anterior")
                    .setMessage(anterior)
                    .setPositiveButton("OK", null)
                    .show()
            } catch (_: Exception) {
            }
        }
    }
}
