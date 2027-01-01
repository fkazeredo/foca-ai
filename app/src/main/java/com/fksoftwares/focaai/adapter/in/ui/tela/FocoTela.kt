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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.EstadoDoFoco
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco
import com.fksoftwares.focaai.domain.regra.Momento
import kotlinx.coroutines.delay

/** Abre sozinha quando uma tarefa começa. O tempo se ajusta aqui mesmo. */
@Composable
fun FocoTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.foco.carregar()
        onPauseOrDispose {}
    }
    val estado = ambiente.foco.estado().observar() ?: return
    val sessao = estado.sessao
    PaginaInterna(
        if (sessao?.descanso() == true) t(R.string.descanso) else t(R.string.foco),
        navegador::voltar,
    ) {
        if (sessao == null) SemSessao(navegador)
        else EmFoco(ambiente, navegador, estado, sessao)
    }
}

@Composable
private fun SemSessao(navegador: Navegador) {
    Text(t(R.string.nada_em_andamento), style = MaterialTheme.typography.headlineSmall)
    Apoio(t(R.string.o_foco_comeca_quando_voce_toca))
    BotaoPrincipal(t(R.string.ver_minhas_tarefas), Modifier.fillMaxWidth()) {
        navegador.aba("tudo")
    }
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
    var ajustando by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(sessao) {
        while (true) {
            agora = ambiente.foco.agora()
            delay(250)
        }
    }
    val item = estado.item
    Text(
        sessao.titulo(),
        Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
    )
    Apoio(resumo(sessao))
    if (!sessao.descanso() && item != null) {
        if (item.item().descricao().isNotEmpty())
            Cartao {
                Text(item.item().descricao(), style = MaterialTheme.typography.bodyLarge)
            }
        val pista = item.item().pista(item.dia())
        if (pista.isNotEmpty()) Apoio(t(R.string.voce_parou_em_x, pista))
    }
    Mostrador(sessao, sessao.decorrido(agora), sessao.restante(agora))
    if (sessao.acabou(agora)) FimDoBloco(ambiente, sessao) { encerrando = true }
    else Controles(ambiente, sessao) { antesDeParar(ambiente, sessao, item) { encerrando = true } }
    if (!sessao.descanso()) {
        ConviteParaAnotar { anotando = true }
        if (item != null) {
            Etapas(item) { ambiente.foco.alternarEtapa(item, it) }
            BotaoSuave(t(R.string.terminei), Modifier.fillMaxWidth()) {
                ambiente.foco.terminar(item) { navegador.aba("hoje") }
            }
        }
        BotaoDeTexto(t(R.string.mudar_a_tecnica)) { ajustando = !ajustando }
        if (ajustando)
            ListaDeMetodos(sessao.metodo()) {
                ajustando = false
                ambiente.foco.trocarMetodo(it)
            }
        estado.proximo?.let { Apoio(t(R.string.depois_vem, it.titulo(), it.comeca().get().hora())) }
    }
    if (anotando) DialogoDeAnotar(ambiente) { anotando = false }
    if (encerrando) DialogoDeEncerrar(ambiente, navegador, sessao) { encerrando = false }
}

/** Parar no meio pode ter regra. No descanso e no fim do bloco, não. */
private fun antesDeParar(
    ambiente: Ambiente,
    sessao: SessaoDeFoco,
    item: ItemDoDia?,
    parar: () -> Unit,
) {
    if (sessao.descanso()) return parar()
    ambiente.freio.antes(
        Momento.PARAR_FOCO,
        { if (item == null) it else it.sobre(item.id(), item.dia()) },
        null,
        parar,
    )
}

@Composable
private fun resumo(sessao: SessaoDeFoco): String {
    val metodo = sessao.metodo()
    val nome = metodo.nome()
    val bloco =
        if (metodo.blocos() == 0) nome
        else t(
            R.string.metodo_e_bloco,
            nome,
            (sessao.bloco() - 1) % metodo.blocos() + 1,
            metodo.blocos(),
        )
    val fim = sessao.terminaEm().orElse(null) ?: return bloco
    return t(R.string.bloco_termina_as, bloco, fim.hora())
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
                        sessao.pausada() -> t(R.string.pausado_no_relogio)
                        sessao.temLimite() -> t(R.string.restantes)
                        else -> t(R.string.de_foco)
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
                Icon(Icons.Rounded.Check, t(R.string.terminar_o_bloco_e_descansar))
            }
        Button(
            { if (sessao.pausada()) ambiente.foco.continuar() else ambiente.foco.pausar() },
            Modifier.heightIn(min = 76.dp).widthIn(min = 148.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(
                if (sessao.pausada()) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                null,
                Modifier.padding(end = 8.dp),
            )
            Text(
                if (sessao.pausada()) t(R.string.continuar) else t(R.string.pausar),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        FilledTonalIconButton(aoEncerrar, Modifier.size(64.dp)) {
            Icon(Icons.Rounded.Stop, t(R.string.encerrar))
        }
    }
}

@Composable
private fun FimDoBloco(ambiente: Ambiente, sessao: SessaoDeFoco, aoEncerrar: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (sessao.descanso())
            BotaoPrincipal(t(R.string.comecar_outro_bloco), Modifier.fillMaxWidth()) {
                ambiente.foco.proximoBloco()
            }
        else {
            if (sessao.metodo().completa(sessao.bloco()))
                Apoio(t(R.string.voce_completou_os_blocos_que_planejou))
            BotaoPrincipal(t(R.string.descansar), Modifier.fillMaxWidth()) {
                ambiente.foco.descansar()
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoSuave(t(R.string.mais_5_min), Modifier.weight(1f)) { ambiente.foco.estender(5) }
            BotaoSuave(t(R.string.parar_por_aqui), Modifier.weight(1f), aoTocar = aoEncerrar)
        }
    }
}

@Composable
private fun ConviteParaAnotar(aoTocar: () -> Unit) {
    Destaque(Modifier.alvo("anotar-no-foco")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    t(R.string.lembrou_de_outra_coisa),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    t(R.string.anote_e_volte_o_relogio_nao),
                    style = MaterialTheme.typography.bodyMedium,
                )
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
                Icon(Icons.Rounded.Edit, t(R.string.anotar))
            }
        }
    }
}

@Composable
private fun DialogoDeAnotar(ambiente: Ambiente, aoFechar: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    fun salvar() {
        if (texto.isNotBlank()) ambiente.foco.anotar(texto)
        aoFechar()
    }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(t(R.string.anotar_para_depois)) },
        text = {
            CampoDeTexto(
                texto,
                t(R.string.o_que_voce_lembrou),
                ditado = true,
                aoTerminar = ::salvar,
            ) {
                texto = it
            }
        },
        confirmButton = { BotaoDeTexto(t(R.string.salvar_e_voltar), aoTocar = ::salvar) },
        dismissButton = { BotaoDeTexto(t(R.string.cancelar), aoTocar = aoFechar) },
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
        title = { Text(t(R.string.parar_por_aqui_pergunta)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Apoio(t(R.string.o_tempo_entra_no_historico))
                if (temItem)
                    CampoDeTexto(pista, t(R.string.onde_voce_parou_opcional), ditado = true) {
                        pista = it
                    }
            }
        },
        confirmButton = {
            BotaoDeTexto(t(R.string.parar_e_salvar)) {
                aoFechar()
                ambiente.foco.encerrar(pista) { navegador.aba("hoje") }
            }
        },
        dismissButton = {
            Row {
                BotaoDeTexto(t(R.string.descartar), perigo = true) {
                    aoFechar()
                    ambiente.foco.descartar()
                }
                BotaoDeTexto(t(R.string.continuar), aoTocar = aoFechar)
            }
        },
    )
}
