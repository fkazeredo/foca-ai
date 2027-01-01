package com.fksoftwares.focaai.adapter.`in`.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Support
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.observar
import com.fksoftwares.focaai.adapter.`in`.ui.componente.t
import com.fksoftwares.focaai.adapter.`in`.ui.tela.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import java.time.LocalDate

private class Aba(val rota: String, @StringRes val nome: Int, val icone: ImageVector)

private val Abas =
    listOf(
        Aba("hoje", R.string.hoje, Icons.Rounded.Home),
        Aba("agenda", R.string.agenda, Icons.Rounded.CalendarMonth),
        Aba("apoio", R.string.apoio, Icons.Rounded.Support),
        Aba("tudo", R.string.tudo, Icons.Rounded.Widgets),
        Aba("rotinas", R.string.rotinas, Icons.Rounded.Repeat),
    )

/** Barra de abas, botão de anotar e a tela atual. O tour usa esta mesma estrutura. */
@Composable
fun Estrutura(ambiente: Ambiente, navegador: Navegador, textoDoTour: String? = null) {
    val lugar = navegador.atual
    val recados = remember { SnackbarHostState() }
    MostrarRecados(ambiente, recados)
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
private fun MostrarRecados(ambiente: Ambiente, recados: SnackbarHostState) {
    val recado = ambiente.recado().observar()
    val contexto = LocalContext.current
    val desfazer = t(R.string.desfazer)
    LaunchedEffect(recado) {
        if (recado == null) return@LaunchedEffect
        val resposta =
            recados.showSnackbar(
                recado.ler(contexto),
                actionLabel = if (recado.desfazer() == null) null else desfazer,
                duration = SnackbarDuration.Short,
            )
        if (resposta == SnackbarResult.ActionPerformed) recado.desfazer().run()
        ambiente.recadoVisto()
    }
}

@Composable
private fun BarraDeAbas(navegador: Navegador) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Abas.forEach { aba ->
            NavigationBarItem(
                selected = navegador.atual.nome == aba.rota,
                onClick = { navegador.aba(aba.rota) },
                icon = { Icon(aba.icone, null) },
                label = {
                    Text(t(aba.nome), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                },
                modifier = Modifier.alvo("aba-${aba.rota}"),
            )
        }
    }
}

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
        "tudo" -> TudoTela(ambiente, navegador, id)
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
        "feriado" -> FeriadoTela(ambiente, navegador, LocalDate.parse(id!!))
        "reorganizar" -> ReorganizarTela(ambiente, navegador)
        "diario" -> DiarioTela(ambiente, navegador)
        "ajustes" -> AjustesTela(ambiente, navegador, id)
        "manual" -> ManualTela(navegador, id?.toInt())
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
