@file:OptIn(ExperimentalMaterial3Api::class)

package com.fksoftwares.focaai.adapter.`in`.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.componente.observar
import com.fksoftwares.focaai.adapter.`in`.ui.tela.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import java.time.LocalDate

private class Aba(val rota: String, val nome: String, val icone: ImageVector)

private val Abas =
    listOf(
        Aba("hoje", "Hoje", Icons.Rounded.Home),
        Aba("agenda", "Agenda", Icons.Rounded.CalendarMonth),
        Aba("listas", "Listas", Icons.AutoMirrored.Rounded.FormatListBulleted),
        Aba("foco", "Foco", Icons.Rounded.Timer),
        Aba("historico", "Histórico", Icons.Rounded.BarChart),
    )
private val ComBotaoDeCriar = setOf("hoje", "agenda", "listas")

/** Barra de abas, botão de criar e a tela atual. O tour usa esta mesma estrutura. */
@Composable
fun Estrutura(ambiente: Ambiente, navegador: Navegador, tituloDoTour: String? = null) {
    val lugar = navegador.atual
    val recados = remember { SnackbarHostState() }
    MostrarRecados(ambiente, recados)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(recados) },
        bottomBar = { if (Abas.any { it.rota == lugar.nome }) BarraDeAbas(navegador) },
        floatingActionButton = {
            if (lugar.nome in ComBotaoDeCriar)
                FloatingActionButton(
                    { navegador.criando = true },
                    Modifier.size(68.dp).alvo("criar"),
                    shape = MaterialTheme.shapes.large,
                    containerColor = cores.destaque.fundo,
                    contentColor = cores.destaque.texto,
                ) {
                    Icon(Icons.Rounded.Add, "Criar", Modifier.size(32.dp))
                }
        },
    ) { espaco ->
        val estados = rememberSaveableStateHolder()
        Box(Modifier.fillMaxSize().padding(espaco).consumeWindowInsets(espaco)) {
            Crossfade(lugar, label = "tela") { atual ->
                estados.SaveableStateProvider("${atual.visita}|${atual.rota}") {
                    Tela(atual, ambiente, navegador, tituloDoTour)
                }
            }
        }
    }
}

@Composable
private fun MostrarRecados(ambiente: Ambiente, recados: SnackbarHostState) {
    val recado = ambiente.recado().observar()
    LaunchedEffect(recado) {
        if (recado == null) return@LaunchedEffect
        val resposta =
            recados.showSnackbar(
                recado.texto(),
                actionLabel = if (recado.desfazer() == null) null else "Desfazer",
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
                    Text(aba.nome, style = MaterialTheme.typography.labelSmall, maxLines = 1)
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
    tituloDoTour: String?,
) {
    val argumentos = lugar.argumentos
    val id = argumentos.firstOrNull()
    fun dia(indice: Int) = argumentos.getOrNull(indice)?.let(LocalDate::parse)
    when (lugar.nome) {
        "agenda" -> AgendaTela(ambiente, navegador)
        "listas" -> ListasTela(ambiente, navegador, id)
        "foco" -> FocoTela(ambiente, navegador, argumentos)
        "historico" -> HistoricoTela(ambiente, navegador)
        "tarefa" -> TarefaTela(ambiente, navegador, id!!)
        "tarefa-form" -> TarefaForm(ambiente, navegador, id, null, tituloDoTour)
        "rotina" -> RotinaTela(ambiente, navegador, id!!, dia(1) ?: LocalDate.now())
        "rotina-form" -> RotinaForm(ambiente, navegador, id)
        "compromisso-form" -> CompromissoForm(ambiente, navegador, id, dia(1))
        "alarme-form" -> AlarmeForm(ambiente, navegador, id)
        "compra-form" -> CompraForm(ambiente, navegador)
        "rua" -> RuaTela(ambiente, navegador)
        "minuto" -> MinutoTela(ambiente, navegador)
        "travado" -> TravadoTela(ambiente, navegador, id)
        "reorganizar" -> ReorganizarTela(ambiente, navegador)
        "diario" -> DiarioTela(ambiente, navegador)
        "ajustes" -> AjustesTela(ambiente, navegador)
        "copia" -> CopiaTela(ambiente, navegador)
        else -> HojeTela(ambiente, navegador)
    }
}

@Composable
fun AppFoca(ambiente: Ambiente, navegador: Navegador) {
    BackHandler(navegador.podeVoltar) { navegador.voltar() }
    Estrutura(ambiente, navegador)
    if (navegador.criando)
        ModalBottomSheet(
            onDismissRequest = { navegador.criando = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            OpcoesDeCriar {
                navegador.criando = false
                navegador.ir(it)
            }
        }
}
