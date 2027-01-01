package com.fivestars.port

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.io.File

/**
 * Five Stars adapter for PanPlay.
 *
 * The launcher deliberately uses PanPlay's documented Activity intent contract
 * instead of linking to its internal Kotlin manager objects. This keeps the
 * integration independent from PanPlay implementation classes at compile time.
 */
object FiveStarsRuntime {
    private const val TAG = "FiveStarsRuntime"
    private const val PANPLAY_ACTIVITY = "dev.zenithblue.panvklauncher.MainActivity"

    fun openManager(activity: Activity) {
        activity.startActivity(
            Intent().setClassName(activity, PANPLAY_ACTIVITY)
                .putExtra("autoprobe", true)
        )
    }

    fun resolveTreePath(activity: Activity, uri: Uri): File? {
        return try {
            val documentId = DocumentsContract.getTreeDocumentId(uri)
            val split = documentId.indexOf(':')
            if (split < 0) return null
            val volume = documentId.substring(0, split)
            val relative = documentId.substring(split + 1).trimStart('/')
            val root = if (volume.equals("primary", ignoreCase = true)) {
                android.os.Environment.getExternalStorageDirectory()
            } else {
                File("/storage", volume)
            }
            File(root, relative).canonicalFile
        } catch (t: Throwable) {
            Log.e(TAG, "Could not resolve selected game tree", t)
            null
        }
    }

    fun preflight(gameDir: File): String? {
        if (!gameDir.isDirectory) return "A pasta selecionada não está acessível pelo Android."
        if (!File(gameDir, "GTA5.exe").isFile) {
            return "GTA5.exe não foi encontrado. Selecione a pasta raiz do GTA V Legacy."
        }
        if (!File(gameDir, "x64").isDirectory) {
            return "A pasta x64 não foi encontrada. A instalação do GTA V parece incompleta."
        }
        return null
    }

    /**
     * PanPlay's MainActivity already supports the run_exe intent extra and
     * dispatches it through its own launch pipeline, including its selected
     * driver, container and launch options.
     */
    fun launch(activity: Activity, gameDir: File) {
        val exe = File(gameDir, "GTA5.exe")
        Log.i(TAG, "Requesting PanPlay launch: ${exe.absolutePath}")
        activity.startActivity(
            Intent().setClassName(activity, PANPLAY_ACTIVITY)
                .putExtra("run_exe", exe.absolutePath)
        )
    }

    fun status(): String = buildString {
        appendLine("RUNTIME: PANPLAY")
        appendLine("Integração: contrato de Activity/Intent")
        appendLine("Inicialização do container e driver: gerenciadas pelo PanPlay")
        append("Estado da execução: consulte os Logs de sessão do PanPlay")
    }
}
