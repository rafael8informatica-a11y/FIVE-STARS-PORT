package com.fivestars.port

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Bg = Color(0xFF070B14)
private val Panel = Color(0xFF101A2B)
private val Blue = Color(0xFF2584FF)
private val Muted = Color(0xFF9AAAC2)
private val White = Color(0xFFF4F7FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.i("FiveStarsStartup", "MAIN_ACTIVITY_CREATE_BEGIN")
        try {
            setContent { FiveStarsApp() }
            android.util.Log.i("FiveStarsStartup", "MAIN_ACTIVITY_COMPOSE_ATTACHED")
        } catch (failure: Exception) {
            showRecoveryScreen(failure)
        } catch (failure: LinkageError) {
            showRecoveryScreen(failure)
        }
    }

    /**
     * Keeps the launcher usable if Compose or an optional linked component fails
     * synchronously during Activity creation. PanPlay is not started from here.
     */
    private fun showRecoveryScreen(failure: Throwable) {
        android.util.Log.e("FiveStarsStartup", "MAIN_ACTIVITY_STARTUP_FAILURE", failure)
        runCatching {
            val reportDir = java.io.File(filesDir, "diagnostics")
            if (reportDir.exists() || reportDir.mkdirs()) {
                val report = java.io.StringWriter()
                failure.printStackTrace(java.io.PrintWriter(report))
                java.io.File(reportDir, "last_startup_failure.txt").writeText(
                    "Five Stars Port startup fallback\\n" +
                        "stage=MainActivity.setContent\\n" +
                        "sdk=${android.os.Build.VERSION.SDK_INT}\\n" +
                        report.toString(),
                    Charsets.UTF_8
                )
            }
        }.onFailure {
            android.util.Log.e("FiveStarsStartup", "Could not save startup fallback report", it)
        }

        val message = android.widget.TextView(this).apply {
            text = "FIVE STARS PORT\\n\\nA interface principal não conseguiu iniciar. " +
                "O launcher foi aberto em modo de recuperação.\\n\\n" +
                "Diagnóstico salvo em Android/data/com.fivestars.port/files/diagnostics."
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            gravity = android.view.Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(android.graphics.Color.rgb(7, 11, 20))
        }
        setContentView(message)
    }
}

@Composable
private fun FiveStarsApp() {
    val context = LocalContext.current
    var folder by remember { mutableStateOf<Uri?>(null) }
    var tab by remember { mutableStateOf("Início") }
    var log by remember { mutableStateOf("Launcher iniciado. Runtime PanPlay conectado.") }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some document providers grant only temporary access; keep the current URI.
            }
            folder = uri
            log = "Pasta selecionada. A validação dos arquivos ainda está pendente."
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Bg, surface = Panel, onBackground = White, onSurface = White)) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0C1422)) {
                    listOf(
                        Triple("Início", Icons.Default.Gamepad, "Início"),
                        Triple("Arquivos", Icons.Default.FolderOpen, "Arquivos"),
                        Triple("Ajustes", Icons.Default.Settings, "Ajustes"),
                        Triple("Logs", Icons.Default.Terminal, "Logs")
                    ).forEach { (label, icon, key) ->
                        NavigationBarItem(
                            selected = tab == key,
                            onClick = { tab = key },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Blue,
                                selectedTextColor = White,
                                indicatorColor = Blue.copy(alpha = .16f),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Header()
                when (tab) {
                    "Início" -> Home(
                        folder != null,
                        if (folder == null) "Nenhuma pasta selecionada" else "Pasta principal selecionada",
                        { picker.launch(null) },
                        {
                            val selected = folder
                            if (selected == null) {
                                log = "Selecione primeiro a pasta raiz do GTA V Legacy."
                                tab = "Logs"
                            } else if (!busy) {
                                val gameDir = FiveStarsRuntime.resolveTreePath(context as android.app.Activity, selected)
                                if (gameDir == null) {
                                    log = "Não foi possível resolver o caminho real da pasta selecionada. Use uma pasta no armazenamento compartilhado principal."
                                    tab = "Logs"
                                } else {
                                    val problem = FiveStarsRuntime.preflight(gameDir)
                                    if (problem != null) {
                                        log = problem
                                        tab = "Logs"
                                    } else {
                                        busy = true
                                        log = "Pré-verificação concluída. Iniciando PanPlay..."
                                        scope.launch {
                                            val result = runCatching {
                                                FiveStarsRuntime.launch(context as android.app.Activity, gameDir)
                                            }.onFailure { failure ->
                                                android.util.Log.e("FiveStarsRuntime", "Could not open PanPlay", failure)
                                            }
                                            log = if (result.isSuccess) {
                                                "Pedido enviado ao PanPlay. Acompanhe a inicialização e os logs na tela do runtime."
                                            } else {
                                                "Não foi possível abrir o PanPlay: ${result.exceptionOrNull()?.message}"
                                            }
                                            busy = false
                                        }
                                    }
                                }
                            }
                        },
                        { tab = "Ajustes" }
                    )
                    "Arquivos" -> FilesPage(folder?.toString() ?: "Nenhuma pasta selecionada") { picker.launch(null) }
                    "Ajustes" -> SettingsPage { FiveStarsRuntime.openManager(context as android.app.Activity) }
                    else -> LogsPage(log)
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Box(Modifier.size(46.dp).background(Brush.linearGradient(listOf(Color(0xFF36A0FF), Color(0xFF1749C6))), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Text("5★", color = White, fontWeight = FontWeight.Black)
        }
        Column {
            Text("FIVE STARS PORT", color = White, fontWeight = FontWeight.ExtraBold)
            Text("ANDROID GAME LAUNCHER", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.weight(1f))
        Surface(color = Color(0xFF14243A), shape = RoundedCornerShape(50)) {
            Text("ALPHA 0.1", color = Color(0xFF78B7FF), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun Home(hasFolder: Boolean, folderLabel: String, choose: () -> Unit, start: () -> Unit, settings: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier.fillMaxWidth().background(
                Brush.linearGradient(listOf(Color(0xFF142B4D), Color(0xFF0D1728), Color(0xFF101A2B))),
                RoundedCornerShape(24.dp)
            ).padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("PROJETO EM DESENVOLVIMENTO", color = Color(0xFF75B8FF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("GRAND THEFT\nAUTO V", color = White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text("GTA V LEGACY • PC → ANDROID", color = Muted, style = MaterialTheme.typography.labelMedium)
                Button(onClick = start, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("INICIAR JOGO", fontWeight = FontWeight.ExtraBold)
                }
                Text("A execução é encaminhada ao PanPlay. O runtime precisa estar configurado antes de iniciar o jogo.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
        Section("CONFIGURAÇÃO DO JOGO")
        InfoCard("Pasta do GTA V", folderLabel, "SELECIONAR", choose)
        Section("PAINEL DO DISPOSITIVO")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("CPU", "Dimensity 810", Modifier.weight(1f))
            Metric("GPU", "Mali-G57 MC2", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("RAM", "6 GB", Modifier.weight(1f))
            Metric("SISTEMA", "Android 14", Modifier.weight(1f))
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Memory, null, tint = Blue)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Perfil de desempenho", color = White, fontWeight = FontWeight.SemiBold)
                    Text("Configurações avançadas após integrar o runtime.", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = settings) { Text("ABRIR") }
            }
        }
        if (!hasFolder) Text("Próximo passo: selecionar a pasta completa do GTA V Legacy.", color = Color(0xFFFFC66D), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Section(text: String) {
    Text(text, color = Muted, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun InfoCard(title: String, subtitle: String, action: String, onClick: () -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.FolderOpen, null, tint = Blue)
            Column(Modifier.weight(1f)) {
                Text(title, color = White, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            Text(action, color = Color(0xFF7DBBFF), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
            Text(value, color = White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun FilesPage(path: String, choose: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("ARQUIVOS DO JOGO", color = White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        InfoCard("Pasta principal", path, "ALTERAR", choose)
        NoteCard("Validação dos arquivos", "A seleção da pasta está disponível. A próxima etapa verificará os arquivos .rpf, as pastas x64 e o executável sem modificar os originais.")
    }
}

@Composable
private fun SettingsPage(onOpenPanPlay: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("PANPLAY E DESEMPENHO", color = White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Button(onClick = onOpenPanPlay, modifier = Modifier.fillMaxWidth()) { Text("ABRIR GERENCIADOR PANPLAY") }
        NoteCard("Resolução", "Configuração será conectada após integrar o runtime.")
        NoteCard("Limite de FPS", "Configuração será conectada após integrar o runtime.")
        NoteCard("Tradutor de CPU", "FEXCore — integração pendente.")
        NoteCard("Gráficos", "Vulkan / DXVK — integração pendente.")
    }
}

@Composable
private fun LogsPage(log: String) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("DIAGNÓSTICO", color = White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        NoteCard("Estado do launcher", log)
        Text("RUNTIME: LANÇAMENTO VIA PANPLAY", color = Color(0xFF78B7FF), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun NoteCard(title: String, body: String) {
    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = White, fontWeight = FontWeight.SemiBold)
            Text(body, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
