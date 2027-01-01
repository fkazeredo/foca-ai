package com.fksoftwares.focaai.adapter.`in`.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Support
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.observar
import com.fksoftwares.focaai.adapter.`in`.ui.componente.t
import com.fksoftwares.focaai.adapter.`in`.ui.tela.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Guardados.Parte
import java.time.LocalDate

/** O nome mais comprido da barra, para caber também com letra grande. */
private val LARGURA_DO_NOME = 66.sp

private class Aba(val rota: String, @StringRes val nome: Int, val icone: ImageVector)

private val Abas =
    listOf(
        Aba("hoje", R.string.hoje, Icons.Rounded.Home),
        Aba("agenda", R.string.agenda, Icons.Rounded.CalendarMonth),
        Aba("rotinas", R.string.rotinas, Icons.Rounded.Repeat),
        Aba("apoio", R.string.apoio, Icons.Rounded.Support),
        Aba("relatorios", R.string.relatorios, Icons.Rounded.Insights),
    )

/** Com letra normal, todas cabem na barra. */
private const val ABAS_A_VISTA = 5

/** Barra de abas, botão de anotar e a tela atual. O tour usa esta mesma estrutura. */
@Composable
fun Estrutura(ambiente: Ambiente, navegador: Navegador, textoDoTour: String? = null) {
    val lugar = navegador.atual
    val recados = remember { SnackbarHostState() }
    MostrarRecados(ambiente, navegador, recados)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(recados) },
        bottomBar = { if (Abas.any { it.rota == lugar.nome }) BarraDeAbas(navegador) },
        floatingActionButton = {
            if (Abas.any { it.rota == lugar.nome })
                ExtendedFloatingActionButton(
                    onClick = { navegador.ir("anotar") },
                    modifier = Modifier.alvo("anotar"),
                    containerColor = cores.destaque.fundo,
                    contentColor = cores.destaque.texto,
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Text(
                        t(R.string.anotar),
                        Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
        },
    ) { espaco ->
        val estados = rememberSaveableStateHolder()
        Box(Modifier.fillMaxSize().padding(espaco).consumeWindowInsets(espaco)) {
            Crossfade(lugar, label = "tela") { atual ->
                estados.SaveableStateProvider("${atual.visita}|${atual.rota}") {
                    Tela(atual, ambiente, navegador, textoDoTour)
                }
            }
        }
    }
}

@Composable
private fun MostrarRecados(
    ambiente: Ambiente,
    navegador: Navegador,
    recados: SnackbarHostState,
) {
    val recado = ambiente.recado().observar()
    val contexto = LocalContext.current
    val desfazer = t(R.string.desfazer)
    val ver = t(R.string.ver)
    LaunchedEffect(recado) {
        if (recado == null) return@LaunchedEffect
        val resposta =
            recados.showSnackbar(
                recado.ler(contexto),
                actionLabel =
                    when {
                        recado.desfazer() != null -> desfazer
                        recado.rota() != null -> ver
                        else -> null
                    },
                duration = SnackbarDuration.Short,
            )
        if (resposta == SnackbarResult.ActionPerformed) {
            recado.desfazer()?.run()
            recado.rota()?.let(navegador::ir)
        }
        ambiente.recadoVisto()
    }
}

/** As cinco abas. Com letra grande, cada uma fica mais larga e a barra rola antes. */
@Composable
private fun BarraDeAbas(navegador: Navegador) {
    val rolagem = rememberScrollState()
    val atual = Abas.indexOfFirst { it.rota == navegador.atual.nome }
    BoxWithConstraints {
        val densidade = LocalDensity.current
        val minima = with(densidade) { LARGURA_DO_NOME.toDp() }
        val largura = maxOf(maxWidth / ABAS_A_VISTA, minima)
        val escondido = with(densidade) { (largura * (atual + 1) - maxWidth).roundToPx() }
        LaunchedEffect(atual, escondido, rolagem.maxValue) {
            if (atual >= 0) rolagem.animateScrollTo(maxOf(0, escondido))
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
            Row(Modifier.horizontalScroll(rolagem)) {
                Abas.forEach { aba -> Row(Modifier.width(largura)) { BotaoDaAba(aba, navegador) } }
            }
        }
    }
}

@Composable
private fun RowScope.BotaoDaAba(aba: Aba, navegador: Navegador) =
    NavigationBarItem(
        selected = navegador.atual.nome == aba.rota,
        onClick = { navegador.aba(aba.rota) },
        icon = { Icon(aba.icone, null) },
        label = { Text(t(aba.nome), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        modifier = Modifier.alvo("aba-${aba.rota}"),
    )

@Composable
private fun Tela(
    lugar: Lugar,
    ambiente: Ambiente,
    navegador: Navegador,
    textoDoTour: String?,
) {
    val argumentos = lugar.argumentos
    val id = argumentos.firstOrNull()
    fun dia(indice: Int) = argumentos.getOrNull(indice)?.let(LocalDate::parse)
    when (lugar.nome) {
        "agenda" -> AgendaTela(ambiente, navegador, id)
        "procurar" -> ProcurarTela(ambiente, navegador)
        "guardados" -> GuardadosTela(ambiente, navegador, Parte.valueOf(id!!))
        "rotinas" -> RotinasTela(ambiente, navegador)
        "rotina-form" ->
            RotinaForm(ambiente, navegador, id, duplicar = argumentos.getOrNull(1) == DUPLICAR)
        "anotar" -> AnotarTela(ambiente, navegador, argumentos, textoDoTour)
        "comecar" -> ComecarTela(ambiente, navegador, id!!, dia(1) ?: LocalDate.now())
        "item" -> ItemTela(ambiente, navegador, id!!, dia(1) ?: LocalDate.now())
        "foco" -> FocoTela(ambiente, navegador)
        "rua" -> RuaTela(ambiente, navegador)
        "ajuda" -> AjudaTela(ambiente, navegador, id!!, dia(1) ?: LocalDate.now())
        "apoio" -> ApoioTela(ambiente, navegador)
        "escolher" -> EscolherTela(ambiente, navegador)
        "retomar" -> RetomarTela(ambiente, navegador)
        "parar" -> PararTela(ambiente, navegador)
        "descansar" -> DescansarTela(ambiente, navegador)
        "calma" -> CalmaTela(ambiente, navegador, argumentos)
        "decisao" -> DecisaoTela(ambiente, navegador, id!!)
        "decisoes" -> DecisoesTela(ambiente, navegador)
        "regras" -> RegrasTela(ambiente, navegador)
        "regra" -> RegraTela(ambiente, navegador, id)
        "freio" -> ChegadaDoAviso(ambiente, navegador, argumentos)
        "relatorios" -> RelatoriosTela(ambiente, navegador)
        "relatorio-exportar" ->
            ExportarRelatorioTela(
                ambiente,
                navegador,
                argumentos[0],
                LocalDate.parse(argumentos[1]),
            )
        "feriado" -> FeriadoTela(ambiente, navegador, LocalDate.parse(id!!))
        "reorganizar" -> ReorganizarTela(ambiente, navegador, id?.let(LocalDate::parse))
        "comprar-remedio" -> ComprarRemedioTela(ambiente, navegador)
        "sobreposicoes" ->
            SobreposicoesTela(ambiente, navegador, id?.let(LocalDate::parse))
        "diario" -> DiarioTela(ambiente, navegador)
        "ajustes" -> AjustesTela(ambiente, navegador, id)
        "manual" -> ManualTela(navegador, id?.toInt())
        "silencio" -> SilencioTela(ambiente, navegador)
        "copia" -> CopiaTela(ambiente, navegador)
        else -> HojeTela(ambiente, navegador)
    }
}

@Composable
fun AppFoca(ambiente: Ambiente, navegador: Navegador) {
    BackHandler(navegador.podeVoltar) { navegador.voltar() }
    val freado = ambiente.freio.aberto().observar() != null
    Box(if (freado) Modifier.clearAndSetSemantics {} else Modifier) {
        Estrutura(ambiente, navegador)
    }
    FreioTela(ambiente, navegador)
}
