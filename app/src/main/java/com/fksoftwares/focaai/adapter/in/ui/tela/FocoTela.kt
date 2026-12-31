package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.EstadoDoFoco
import com.fksoftwares.focaai.domain.foco.Alvo
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalDate
import kotlinx.coroutines.delay

/** @param escolhido "tarefa/ID" ou "rotina/ID/DIA" quando a pessoa veio de um item. */
@Composable
fun FocoTela(ambiente: Ambiente, navegador: Navegador, escolhido: List<String>) {
    LifecycleResumeEffect(ambiente) {
        ambiente.foco.carregar()
        onPauseOrDispose {}
    }
    val estado = ambiente.foco.estado().observar() ?: return
    if (estado.sessao == null) Preparar(ambiente, estado, escolhido)
    else EmFoco(ambiente, navegador, estado, estado.sessao)
}

@Composable
private fun Preparar(ambiente: Ambiente, estado: EstadoDoFoco, escolhido: List<String>) {
    var codigo by rememberSaveable { mutableStateOf(estado.metodoPreferido.codigo()) }
    var titulo by rememberSaveable { mutableStateOf("") }
    val id = escolhido.getOrNull(1)
    LaunchedEffect(id) {
        when (escolhido.firstOrNull()) {
            "tarefa" -> ambiente.tarefa.abrir(Id.de(id))
            "rotina" -> ambiente.rotina.abrir(Id.de(id))
        }
    }
    val tarefa = ambiente.tarefa.tarefa().observar()?.takeIf { it.id().valor() == id }
    val rotina = ambiente.rotina.rotina().observar()?.takeIf { it.id().valor() == id }
    val nomeDoItem = tarefa?.titulo() ?: rotina?.titulo()
    val metodo = MetodoDeFoco.de(codigo)
    val pedirNotificacao = pedidoDeNotificacao()
    PaginaDeAba("Foco", sobre = nomeDoItem) {
        if (nomeDoItem == null)
            item(key = "titulo") {
                CampoDeTexto(titulo, "No que você vai trabalhar?", ditado = true) { titulo = it }
            }
        item(key = "metodo") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Como você quer contar o tempo?", style = MaterialTheme.typography.titleSmall)
                Opcoes(
                    MetodoDeFoco.PRONTOS.map { it.codigo() to it.nome() } + (MEU to "Meu tempo"),
                    if (codigo.startsWith(MEU)) MEU else codigo,
                ) {
                    codigo = if (it == MEU) MetodoDeFoco.personalizado(30, 5).codigo() else it
                }
                Apoio(descricao(metodo))
            }
        }
        if (codigo.startsWith(MEU))
            item(key = "meu-tempo") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EscolhaDeDuracao("Foco", metodo.minutos(), listOf(10, 20, 30, 40, 60)) {
                        val foco = it.coerceIn(1, 240)
                        codigo = MetodoDeFoco.personalizado(foco, metodo.pausa()).codigo()
                    }
                    EscolhaDeDuracao("Pausa", metodo.pausa(), listOf(3, 5, 10, 15)) {
                        val pausa = it.coerceIn(1, 60)
                        codigo = MetodoDeFoco.personalizado(metodo.minutos(), pausa).codigo()
                    }
                }
            }
        item(key = "comecar") {
            BotaoPrincipal("Começar", Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow) {
                pedirNotificacao()
                val alvo =
                    when {
                        tarefa != null -> Alvo.tarefa(tarefa.id())
                        rotina != null -> Alvo.rotina(rotina.id(), LocalDate.parse(escolhido[2]))
                        else -> Alvo.livre()
                    }
                val nome = nomeDoItem ?: titulo.ifBlank { "Foco livre" }
                ambiente.foco.iniciar(nome, alvo, metodo) {}
            }
        }
        if (estado.distracoes.isNotEmpty())
            item(key = "anotadas") {
                Apoio(
                    if (estado.distracoes.size == 1) "Você tem 1 anotação guardada em Listas."
                    else "Você tem ${estado.distracoes.size} anotações guardadas em Listas."
                )
            }
    }
}

private const val MEU = "MEU"

private fun descricao(metodo: MetodoDeFoco): String =
    when (metodo.codigo()) {
        "FLOWTIME" -> "Pare quando sentir que precisa. A pausa acompanha o tempo que você fez."
        "LIVRE" -> "Só conta o tempo, sem limite."
        "POMODORO" -> "25 min de foco e 5 de pausa. A cada quatro blocos, a pausa é de 15."
        else -> "${metodo.minutos()} min de foco e ${metodo.pausa()} de pausa."
    }

@Composable
private fun EmFoco(
    ambiente: Ambiente,
    navegador: Navegador,
    estado: EstadoDoFoco,
    sessao: SessaoDeFoco,
) {
    var agora by remember(sessao) { mutableStateOf(ambiente.foco.agora()) }
    var anotando by rememberSaveable { mutableStateOf(false) }
    var encerrando by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(sessao) {
        while (true) {
            agora = ambiente.foco.agora()
            delay(250)
        }
    }
    val acabou = sessao.acabou(agora)
    PaginaDeAba(if (sessao.descanso()) "Descanso" else "Foco", sobre = resumo(sessao)) {
        if (!sessao.descanso())
            item(key = "titulo") {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        sessao.titulo(),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    if (estado.passo != null) Apoio(estado.passo)
                }
            }
        item(key = "relogio") { Mostrador(sessao, sessao.decorrido(agora), sessao.restante(agora)) }
        item(key = "controles") {
            if (acabou) FimDoBloco(ambiente, sessao) { encerrando = true }
            else Controles(ambiente, sessao) { encerrando = true }
        }
        if (!sessao.descanso()) {
            item(key = "anotar") { ConviteParaAnotar { anotando = true } }
            if (estado.proximoCompromisso != null)
                item(key = "proximo") {
                    Apoio("${estado.nomeDoProximo} às ${estado.proximoCompromisso.hora()}.")
                }
        }
    }
    if (anotando) DialogoDeAnotar(ambiente) { anotando = false }
    if (encerrando) DialogoDeEncerrar(ambiente, navegador, sessao) { encerrando = false }
}

private fun resumo(sessao: SessaoDeFoco): String {
    val bloco =
        if (sessao.metodo().temCiclos()) "Bloco ${(sessao.bloco() - 1) % 4 + 1} de 4"
        else sessao.metodo().nome()
    val fim = sessao.terminaEm().map { ", termina às ${it.hora()}" }.orElse("")
    return bloco + fim
}

@Composable
private fun Mostrador(sessao: SessaoDeFoco, decorrido: Long, restante: Long) {
    val principal = MaterialTheme.colorScheme.primary
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    val total = decorrido + restante
    val fracao = if (!sessao.temLimite() || total == 0L) 1f else restante / total.toFloat()
    val texto = contagem(if (sessao.temLimite()) restante else decorrido)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.widthIn(max = 292.dp).fillMaxWidth(0.84f).aspectRatio(1f).alvo("cronometro"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val grossura = 20.dp.toPx()
                val area = Size(size.width - grossura, size.height - grossura)
                val canto = Offset(grossura / 2, grossura / 2)
                val traco = Stroke(grossura, cap = StrokeCap.Round)
                drawArc(trilho, 0f, 360f, false, canto, area, style = traco)
                drawArc(principal, -90f, 360f * fracao, false, canto, area, style = traco)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    texto,
                    style =
                        if (texto.length > 5) MaterialTheme.typography.displayMedium
                        else MaterialTheme.typography.displayLarge,
                    maxLines = 1,
                )
                Apoio(
                    when {
                        sessao.pausada() -> "pausado"
                        sessao.temLimite() -> "restantes"
                        else -> "de foco"
                    }
                )
            }
        }
    }
}

@Composable
private fun Controles(ambiente: Ambiente, sessao: SessaoDeFoco, aoEncerrar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!sessao.descanso())
            FilledTonalIconButton(
                ambiente.foco::descansar,
                Modifier.size(64.dp),
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        cores.rotina.fundo,
                        cores.rotina.texto,
                    ),
            ) {
                Icon(Icons.Rounded.Check, "Terminar o bloco e descansar")
            }
        Button(
            { if (sessao.pausada()) ambiente.foco.continuar() else ambiente.foco.pausar() },
            Modifier.heightIn(min = 76.dp).widthIn(min = 148.dp),
        ) {
            Icon(
                if (sessao.pausada()) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                null,
                Modifier.padding(end = 8.dp),
            )
            Text(
                if (sessao.pausada()) "Continuar" else "Pausar",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        FilledTonalIconButton(aoEncerrar, Modifier.size(64.dp)) {
            Icon(Icons.Rounded.Stop, "Encerrar")
        }
    }
}

@Composable
private fun FimDoBloco(ambiente: Ambiente, sessao: SessaoDeFoco, aoEncerrar: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (sessao.descanso())
            BotaoPrincipal("Começar outro bloco", Modifier.fillMaxWidth()) {
                ambiente.foco.proximoBloco()
            }
        else
            BotaoPrincipal("Descansar", Modifier.fillMaxWidth()) { ambiente.foco.descansar() }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoSuave("Mais 5 min", Modifier.weight(1f)) { ambiente.foco.estender(5) }
            BotaoSuave("Parar por aqui", Modifier.weight(1f), aoTocar = aoEncerrar)
        }
    }
}

@Composable
private fun ConviteParaAnotar(aoTocar: () -> Unit) {
    Destaque(Modifier.alvo("anotar")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Lembrou de outra coisa?", style = MaterialTheme.typography.titleMedium)
                Text("Anote aqui. O relógio não para.", style = MaterialTheme.typography.bodyMedium)
            }
            FilledIconButton(
                aoTocar,
                Modifier.size(52.dp),
                colors =
                    IconButtonDefaults.filledIconButtonColors(
                        cores.destaque.texto,
                        cores.destaque.fundo,
                    ),
            ) {
                Icon(Icons.Rounded.Edit, "Anotar")
            }
        }
    }
}

@Composable
private fun DialogoDeAnotar(ambiente: Ambiente, aoFechar: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    fun guardar() {
        if (texto.isNotBlank()) ambiente.foco.anotar(texto)
        aoFechar()
    }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Anotar para depois") },
        text = {
            CampoDeTexto(texto, "O que você lembrou?", ditado = true, aoTerminar = ::guardar) {
                texto = it
            }
        },
        confirmButton = { BotaoDeTexto("Guardar e voltar", aoTocar = ::guardar) },
        dismissButton = { BotaoDeTexto("Cancelar", aoTocar = aoFechar) },
    )
}

@Composable
private fun DialogoDeEncerrar(
    ambiente: Ambiente,
    navegador: Navegador,
    sessao: SessaoDeFoco,
    aoFechar: () -> Unit,
) {
    var pista by rememberSaveable { mutableStateOf("") }
    val temItem = sessao.alvo().item().isPresent && !sessao.descanso()
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Parar por aqui?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Apoio("O tempo entra no histórico.")
                if (temItem)
                    CampoDeTexto(pista, "Onde você parou? (opcional)", ditado = true) { pista = it }
            }
        },
        confirmButton = {
            BotaoDeTexto("Parar e guardar") {
                aoFechar()
                ambiente.foco.encerrar(pista) { navegador.aba("hoje") }
            }
        },
        dismissButton = {
            Row {
                BotaoDeTexto("Descartar", perigo = true) {
                    aoFechar()
                    ambiente.foco.descartar()
                }
                BotaoDeTexto("Continuar", aoTocar = aoFechar)
            }
        },
    )
}
