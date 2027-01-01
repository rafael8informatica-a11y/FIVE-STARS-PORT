package com.fivestars.port

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import dev.zenithblue.panvklauncher.ContainerManager
import dev.zenithblue.panvklauncher.ContentManager
import dev.zenithblue.panvklauncher.DriverManager
import java.io.File

/**
 * Five Stars adapter for the pinned PanPlay 1.2.7 engine.
 * Keeps the GTA profile and launcher identity separate from the PanPlay manager.
 */
object FiveStarsRuntime {
    private const val TAG = "FiveStarsRuntime"
    private val required = setOf("imagefs", "Proton", "FEXCore")

    fun openManager(activity: Activity) {
        activity.startActivity(
            Intent(activity, dev.zenithblue.panvklauncher.MainActivity::class.java)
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

    fun preflight(activity: Activity, gameDir: File): String? {
        if (!gameDir.isDirectory) return "A pasta selecionada não está acessível pelo Android."
        val exe = File(gameDir, "GTA5.exe")
        if (!exe.isFile) return "GTA5.exe não foi encontrado na pasta selecionada. Selecione a pasta raiz do GTA V Legacy."
        if (!File(gameDir, "x64").isDirectory) return "A pasta x64 não foi encontrada. A instalação do GTA V parece incompleta."
        val installed = ContentManager.list(activity)
        val missing = required.filter { type -> installed.none { it.type == type } }
        if (missing.isNotEmpty()) {
            return "Faltam componentes obrigatórios do PanPlay: ${missing.joinToString()}. Abra o Gerenciador PanPlay e instale Proton, imagefs (bionic) e FEXCore."
        }
        if (!ContainerManager.isSetup(activity)) {
            return "O container Wine ainda não foi preparado. Abra o Gerenciador PanPlay, instale os componentes e aguarde a preparação do container."
        }
        val driver = DriverManager.getSelectedDriver(activity, DriverManager.getDrivers(activity))
        if (!File(driver.libPath).isFile) {
            return "O driver Vulkan selecionado não foi encontrado: ${driver.libPath}. Abra o Gerenciador PanPlay e verifique os drivers."
        }
        return null
    }

    fun launch(activity: Activity, gameDir: File, onLine: (String) -> Unit): Int {
        val exe = File(gameDir, "GTA5.exe")
        Log.i(TAG, "Starting GTA V Legacy via PanPlay: ${exe.absolutePath}")
        onLine("PanPlay 1.2.7: iniciando GTA V Legacy...")
        onLine("Jogo: ${gameDir.absolutePath}")
        return ContainerManager.runExe(activity, exe.absolutePath, onLine)
    }

    fun status(activity: Activity): String {
        val installed = ContentManager.list(activity)
        val lines = mutableListOf("RUNTIME: PANPLAY 1.2.7")
        for (type in listOf("imagefs", "Proton", "FEXCore", "DXVK", "VKD3D")) {
            val entries = installed.filter { it.type == type }
            lines += "${type}: ${if (entries.isEmpty()) "AUSENTE" else entries.joinToString { it.versionName }}"
        }
        lines += "Container Wine: ${if (ContainerManager.isSetup(activity)) "PREPARADO" else "NÃO PREPARADO"}"
        lines += "Wine em execução: ${if (ContainerManager.isRunning()) "SIM" else "NÃO"}"
        val drivers = DriverManager.getDrivers(activity)
        val selected = DriverManager.getSelectedDriver(activity, drivers)
        lines += "Driver: ${selected.name} — ${if (File(selected.libPath).isFile) "arquivo presente" else "arquivo ausente"}"
        return lines.joinToString("\n")
    }
}
