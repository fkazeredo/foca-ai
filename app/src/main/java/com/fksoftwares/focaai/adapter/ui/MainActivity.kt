package com.fksoftwares.focaai.adapter.ui

import android.content.*
import android.os.*
import android.speech.*
import android.widget.Toast
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.fksoftwares.focaai.adapter.out.*
import com.fksoftwares.focaai.application.*
import com.fksoftwares.focaai.configuration.App
import com.fksoftwares.focaai.domain.*
import java.text.NumberFormat
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.*
import kotlinx.coroutines.*

val pt = Locale.forLanguageTag("pt-BR")

fun dia(d: LocalDate) = d.format(DateTimeFormatter.ofPattern("EEE, dd 'de' MMM", pt))

fun dinheiro(n: Long) = NumberFormat.getCurrencyInstance(pt).format(n / 100.0)

fun valor(s: String) =
    s.ifBlank { "0" }
        .replace(',', '.')
        .toBigDecimal()
        .movePointRight(2)
        .longValueExact()
        .also { require(it in 0..99999999999L) }

fun hora(n: Long) = Alertas.local(n).format(DateTimeFormatter.ofPattern("HH:mm"))

fun agora() = System.currentTimeMillis()

fun aviso(c: Context, t: String) = Toast.makeText(c, t, Toast.LENGTH_SHORT).show()

class MainActivity : ComponentActivity() {
    private val painel by viewModels<Painel>()
    private var retomadas by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        retomadas++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val app = application as App
        app.pronto {
            if (isDestroyed) return@pronto
            painel.c = app.estado
            if (savedInstanceState == null) {
                if (app.estado.opcao("tour", "0") == "0") painel.abrir("Tour")
                painel.destino(intent.getStringExtra("alvo"))
            }
            Alarmes.programar(this, app.estado)
            setContent { Raiz(painel, app, retomadas) }
        }
    }
}

@Composable
fun Titulo(s: String) = Text(s, fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)

@Composable
fun Nota(s: String) =
    Text(
        s,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

@Composable
fun Acao(s: String, f: () -> Unit) {
    Button(
        onClick = f,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(s, fontSize = 16.sp)
    }
}

@Composable
fun Link(s: String, f: () -> Unit) {
    TextButton(onClick = f, modifier = Modifier.heightIn(min = 48.dp)) { Text(s, fontSize = 15.sp) }
}

@Composable
fun Linha(s: String, sub: String = "", f: () -> Unit) {
    Surface(
        onClick = f,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(17.dp)) {
            Text(s, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (sub.isNotEmpty()) Nota(sub)
        }
    }
}

@Composable
fun Caixa(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(19.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        content = content,
    )
}

@Composable
fun Campo(s: String, v: String, multi: Boolean = false, f: (String) -> Unit) {
    OutlinedTextField(
        v,
        f,
        label = { Text(s) },
        singleLine = !multi,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
    )
}

@Composable
fun Opcoes(itens: List<String>, v: String, f: (String) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        itens.forEach {
            FilterChip(it == v, { f(it) }, { Text(it) }, modifier = Modifier.heightIn(min = 48.dp))
        }
    }
}

@Composable
fun Chave(s: String, v: Boolean, f: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(s, Modifier.weight(1f))
        Switch(v, f)
    }
}

@Composable fun texto(v: String = "") = remember { mutableStateOf(v) }

@Composable fun flag(v: Boolean = false) = remember { mutableStateOf(v) }

class Tela(val p: Painel, val app: App) {
    var versao by mutableIntStateOf(0)
    val c
        get() = p.c

    val a
        get() = c.agenda()

    fun ir(s: String) {
        p.abrir(s)
        versao++
    }

    fun novo(t: String = "Tarefa", d: LocalDate = LocalDate.now()) {
        p.novo(t, d)
        versao++
    }

    fun abrir(t: Item, d: LocalDate) {
        p.detalhes(t, d)
        versao++
    }

    fun salvar() {
        app.salvar()
        versao++
    }

    fun pref(k: String, v: String) {
        c.configurar(k, v)
        salvar()
    }

    fun fechar() {
        if (p.tela == "Tour") pref("tour", "1")
        ir("Hoje")
    }

    fun tentar(f: () -> Unit) {
        try {
            f()
        } catch (e: RuntimeException) {
            aviso(app, "Confira os valores, a data e o horário.")
        }
    }
}

@Composable
fun Raiz(p: Painel, app: App, retomadas: Int) {
    val u = remember { Tela(p, app) }
    LaunchedEffect(retomadas) { u.versao++ }
    val versao = u.versao
    val escuro =
        when (p.c.opcao("tema", "Sistema")) {
            "Claro" -> false
            "Escuro" -> true
            else -> isSystemInDarkTheme()
        }
    val cores =
        if (escuro)
            darkColorScheme(
                primary = Color(0xff8ce0cc),
                onPrimary = Color(0xff002f29),
                surface = Color(0xff111b1a),
                secondaryContainer = Color(0xff193e36),
                surfaceContainerLow = Color(0xff1d2927),
            )
        else
            lightColorScheme(
                primary = Color(0xff006859),
                surface = Color(0xfffcfdfb),
                background = Color(0xfffcfdfb),
                secondaryContainer = Color(0xffdcf4ed),
                surfaceContainerLow = Color(0xffeff4f2),
                onSurfaceVariant = Color(0xff405550),
            )
    val abas = listOf("Hoje", "Agenda", "Foco", "Mais")
    val icones =
        listOf(
            Icons.Outlined.Home,
            Icons.Outlined.CalendarMonth,
            Icons.Outlined.Timer,
            Icons.Outlined.GridView,
        )
    val pagina = p.tela
    val principal = pagina in abas
    BackHandler(pagina != "Hoje") { u.fechar() }
    MaterialTheme(colorScheme = cores) {
        Scaffold(
            containerColor = cores.surface,
            bottomBar = {
                if (principal)
                    NavigationBar(containerColor = cores.surface) {
                        abas.forEachIndexed { i, s ->
                            NavigationBarItem(
                                selected = s == pagina,
                                onClick = { u.ir(s) },
                                icon = { Icon(icones[i], null) },
                                label = { Text(s) },
                            )
                        }
                    }
            },
        ) { space ->
            key(pagina) {
                Column(
                    Modifier.padding(space)
                        .imePadding()
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (!principal)
                            IconButton(onClick = { u.fechar() }) {
                                Icon(Icons.Outlined.Close, "Fechar")
                            }
                        Text(
                            pagina,
                            Modifier.weight(1f),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (principal) Link("Um minuto") { u.ir("Um minuto") }
                    }
                    with(u) { Conteudo(pagina, versao) }
                    Spacer(Modifier.height(26.dp))
                }
            }
        }
    }
}

@Composable
fun Tela.Conteudo(s: String, versao: Int) {
    when (s) {
        "Hoje" -> Hoje()
        "Agenda" -> Calendario()
        "Novo",
        "Editar" -> Editor()
        "Detalhes" -> Detalhes()
        "Meu dia mudou" -> Replanejar()
        "Foco" -> Focar()
        "Modo Rua" -> Rua()
        "Um minuto" -> Pausa()
        "Tour" -> Tour()
        "Ajuda" -> Ajuda()
        "Panorama",
        "Observações",
        "Diário",
        "Backup" -> Relatorios(s)
        "Ajustes" -> Ajustes()
        "Mais" -> {
            Linha("Listas", "Tarefas, rotinas e compras") { ir("Listas") }
            Linha("Alarmes", "Despertador e horários") { ir("Alarmes") }
            Linha("Panorama", "Semana, diário e observações") { ir("Panorama") }
            Linha("Meu dia mudou", "Reorganizar o que ainda cabe") { ir("Meu dia mudou") }
            Linha("Ajuda", "Uma orientação por vez") { ir("Ajuda") }
            Linha("Ajustes", "Aparência, avisos, backup e tour") { ir("Ajustes") }
        }
        else -> Listas(s)
    }
}
