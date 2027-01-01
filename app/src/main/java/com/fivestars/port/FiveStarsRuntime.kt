package com.fivestars.port

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.io.File

/** Five Stars adapter for PanPlay's documented Activity/Intent launch contract. */
object FiveStarsRuntime {
    private const val TAG = "FiveStarsRuntime"
    private const val PANPLAY_ACTIVITY = "dev.zenithblue.panvklauncher.MainActivity"

    fun openManager(activity: Activity) {
        activity.startActivity(
            Intent().setClassName(activity, PANPLAY_ACTIVITY).putExtra("autoprobe", true)
        )
    }

    /** Resolve a SAF tree URI only when it maps to a readable mounted-storage path. */
    fun resolveTreePath(activity: Activity, uri: Uri): File? {
        return try {
            val documentId = DocumentsContract.getTreeDocumentId(uri)
            val split = documentId.indexOf(':')
            if (split <= 0) {
                Log.e(TAG, "Unsupported SAF tree document ID: " + documentId)
                return null
            }

            val volume = documentId.substring(0, split)
            val relative = documentId.substring(split + 1).trimStart('/')
            val root = (if (volume.equals("primary", ignoreCase = true)) {
                android.os.Environment.getExternalStorageDirectory()
            } else {
                File("/storage", volume)
            }).canonicalFile

            val candidate = File(root, relative).canonicalFile
            val rootPrefix = root.path.trimEnd(File.separatorChar) + File.separator
            if (candidate != root && !candidate.path.startsWith(rootPrefix)) {
                Log.e(TAG, "Rejected SAF path outside storage root: " + candidate)
                return null
            }
            if (!candidate.isDirectory || !candidate.canRead()) {
                Log.e(TAG, "Selected game directory is not readable: " + candidate)
                return null
            }
            Log.i(TAG, "Resolved GTA V directory: " + candidate)
            candidate
        } catch (t: Throwable) {
            Log.e(TAG, "Could not resolve selected game tree", t)
            null
        }
    }

    /**
     * Accepts trimmed Portlite layouts without requiring optional DLC archives.
     * PanPlay/Wine remains responsible for runtime dependencies and execution.
     */
    fun preflight(gameDir: File): String? {
        val root = runCatching { gameDir.canonicalFile }.getOrNull()
            ?: return "Não foi possível resolver o caminho da pasta do GTA V."
        if (!root.isDirectory || !root.canRead()) {
            return "A pasta selecionada não está acessível para leitura pelo Android."
        }

        val exe = File(root, "GTA5.exe")
        if (!exe.isFile || !exe.canRead() || exe.length() <= 0L) {
            return "GTA5.exe não foi encontrado ou não pode ser lido. Selecione a pasta raiz extraída do GTA V Portlite/Legacy."
        }
        val x64 = File(root, "x64")
        if (!x64.isDirectory || !x64.canRead()) {
            return "A pasta x64 não foi encontrada ou não pode ser lida. Extraia o conteúdo do Portlite antes de iniciar."
        }

        Log.i(TAG, "GTA V preflight passed: root=" + root + " exeBytes=" + exe.length())
        return null
    }

    /** PanPlay consumes run_exe and dispatches it through its configured container. */
    fun launch(activity: Activity, gameDir: File) {
        val root = gameDir.canonicalFile
        val exe = File(root, "GTA5.exe").canonicalFile
        require(exe.parentFile == root && exe.isFile && exe.canRead()) {
            "GTA5.exe is not a readable file inside the selected game directory"
        }

        Log.i(TAG, "Requesting PanPlay launch: exe=" + exe + " root=" + root)
        activity.startActivity(
            Intent().setClassName(activity, PANPLAY_ACTIVITY)
                .putExtra("run_exe", exe.absolutePath)
        )
    }

    fun status(): String = buildString {
        appendLine("RUNTIME: PANPLAY")
        appendLine("Integração: contrato de Activity/Intent")
        appendLine("Jogo: GTA V Portlite/Legacy (GTA5.exe)")
        appendLine("Container, driver e inicialização: gerenciados pelo PanPlay")
        append("Estado real da execução: consulte os Logs de sessão do PanPlay")
    }
}
