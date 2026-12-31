package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.historico.Panorama
import com.fksoftwares.focaai.domain.historico.Periodo
import com.fksoftwares.focaai.domain.historico.Periodo.Tamanho
import com.fksoftwares.focaai.domain.historico.Registro
import com.fksoftwares.focaai.domain.historico.SugestaoDeEstimativa
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro.*
import java.time.LocalDate

@Composable
fun HistoricoTela(ambiente: Ambiente, navegador: Navegador) {
    var tamanho by rememberSaveable { mutableStateOf(Tamanho.SEMANA) }
    var dia by rememberSaveable { mutableStateOf(LocalDate.now()) }
    val periodo = Periodo.de(tamanho, dia)
    LifecycleResumeEffect(ambiente, tamanho, dia) {
        ambiente.historico.carregar(periodo)
        onPauseOrDispose {}
    }
    val panorama = ambiente.historico.panorama().observar() ?: return
    val sugestoes = ambiente.historico.sugestoes().observar().orEmpty()
    PaginaDeAba("Histórico", acoes = { MenuDoHistorico(ambiente, navegador, periodo) }) {
        item(key = "modo") {
            Segmentos(
                listOf(Tamanho.DIA to "Dia", Tamanho.SEMANA to "Semana", Tamanho.MES to "Mês"),
                tamanho,
            ) {
                tamanho = it
            }
        }
        item(key = "periodo") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ dia = periodo.anterior().inicio() }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Período anterior")
                }
                Text(
                    nome(periodo),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                IconButton(
                    { dia = periodo.seguinte().inicio() },
                    enabled = periodo.fim() < LocalDate.now(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Período seguinte")
                }
            }
        }
        item(key = "foco") { TempoEmFoco(panorama) }
        item(key = "numeros") { Numeros(panorama) }
        sugestoes.take(1).forEach { sugestao ->
            item(key = "sugestao") {
                CartaoDeEstimativa(sugestao) {
                    ambiente.historico.usarEstimativa(sugestao, periodo)
                }
            }
        }
        registros(panorama)
    }
}

private fun nome(periodo: Periodo): String =
    when (periodo.tamanho()) {
        Tamanho.DIA -> periodo.inicio().curto()
        Tamanho.SEMANA ->
            if (periodo.contem(LocalDate.now())) "Esta semana"
            else "${periodo.inicio().curto()} a ${periodo.fim().curto()}"
        else -> periodo.inicio().mes()
    }

@Composable
private fun TempoEmFoco(panorama: Panorama) {
    Cartao(Modifier.alvo("grafico")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Apoio("Tempo em foco", Modifier.weight(1f))
            Text(
                duracao(panorama.segundosEmFoco() / 60),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        if (panorama.periodo().tamanho() != Tamanho.DIA) Barras(panorama)
    }
}

@Composable
private fun Barras(panorama: Panorama) {
    val dias = panorama.periodo().dias()
    val minutos = dias.map { panorama.focoEm(it) / 60 }
    val maior = maxOf(1, minutos.max())
    val semana = dias.size == 7
    val esquema = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        dias.forEachIndexed { indice, dia ->
            val hoje = dia == LocalDate.now()
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) {
                    contentDescription = "${dia.curto()}: ${duracao(minutos[indice])} de foco"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (semana)
                    Text(
                        if (minutos[indice] == 0L) "" else duracao(minutos[indice]).replace(" min", "m"),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                    )
                Box(
                    Modifier.widthIn(max = 26.dp)
                        .fillMaxWidth(if (semana) 1f else 0.7f)
                        .height(maxOf(4f, 84f * minutos[indice] / maior).dp)
                        .background(
                            when {
                                minutos[indice] == 0L -> esquema.surfaceContainerHighest
                                hoje -> esquema.primary
                                else -> cores.barraPassada
                            },
                            MaterialTheme.shapes.extraSmall,
                        )
                )
                if (semana)
                    Text(
                        LetrasDaSemana[dia.dayOfWeek.value - 1],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hoje) esquema.onSurface else esquema.onSurfaceVariant,
                    )
            }
        }
    }
}

@Composable
private fun Numeros(panorama: Panorama) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Numero(panorama.quantos(TAREFA_CONCLUIDA), "tarefas", Modifier.weight(1f))
        Numero(panorama.quantos(ROTINA_CONCLUIDA), "rotinas", Modifier.weight(1f))
        Numero(panorama.quantos(ADIAMENTO), "adiados", Modifier.weight(1f))
    }
}

@Composable
private fun Numero(valor: Long, nome: String, modifier: Modifier) {
    Cartao(modifier) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text("$valor", style = MaterialTheme.typography.headlineSmall)
            Apoio(nome)
        }
    }
}

@Composable
private fun CartaoDeEstimativa(sugestao: SugestaoDeEstimativa, aoUsar: () -> Unit) {
    Destaque {
        Text(
            "“${sugestao.titulo()}” foi estimada em ${sugestao.minutosEstimados()} min e levou " +
                "${sugestao.minutosReais()} nas últimas ${sugestao.amostras()} vezes.",
            style = MaterialTheme.typography.titleSmall,
        )
        BotaoSuave("Usar ${sugestao.minutosReais()} min", aoTocar = aoUsar)
    }
}

private fun LazyListScope.registros(panorama: Panorama) {
    if (panorama.registros().isEmpty())
        item(key = "vazio") {
            Vazio(
                "Nada registrado aqui",
                "Quando você concluir algo ou usar o Foco, aparece nesta lista com a hora.",
            )
        }
    panorama.registros().groupBy { it.dia() }.forEach { (dia, registros) ->
        item(key = "titulo-$dia") { Secao(dia.curto()) }
        item(key = "dia-$dia") { GrupoDeLinhas(registros) { LinhaDeRegistro(it) } }
    }
}

@Composable
private fun LinhaDeRegistro(registro: Registro) {
    val (icone, par) =
        when (registro.tipo()) {
            TAREFA_CONCLUIDA -> Icons.Rounded.Check to cores.rotina
            ROTINA_CONCLUIDA -> Icons.Rounded.Repeat to cores.rotina
            FOCO -> Icons.Rounded.Timer to cores.tarefa
            DESCANSO -> Icons.Rounded.Coffee to cores.tarefa
            ADIAMENTO -> Icons.Rounded.Snooze to cores.alarme
            ALARME_DISPENSADO -> Icons.Rounded.Alarm to cores.alarme
            DISTRACAO -> Icons.Rounded.Edit to cores.alarme
            SAIDA -> Icons.AutoMirrored.Rounded.DirectionsWalk to cores.compromisso
            PAUSA -> Icons.Rounded.Air to cores.tarefa
            else -> Icons.Rounded.ShoppingBag to cores.compra
        }
    Linha(
        registro.titulo(),
        detalhe = detalhe(registro),
        inicio = {
            Text(
                registro.quando().hora(),
                Modifier.width(46.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Selo(icone, par)
        },
    )
}

private fun detalhe(registro: Registro): String =
    when (registro.tipo()) {
        TAREFA_CONCLUIDA -> "Tarefa concluída"
        ROTINA_CONCLUIDA -> "Rotina concluída"
        FOCO -> "${duracao(registro.segundos() / 60)} de foco"
        DESCANSO -> "${duracao(registro.segundos() / 60)} de descanso"
        ADIAMENTO -> "Adiado por 10 min"
        ALARME_DISPENSADO -> "Alarme"
        DISTRACAO -> "Anotado para depois"
        SAIDA -> "Gastou ${registro.valor().texto()}"
        COMPRA_ADIADA -> "Compra adiada"
        COMPRA_DESCARTADA -> "Desistiu da compra"
        COMPRA_FEITA -> if (registro.valor().positivo()) registro.valor().texto() else "Comprado"
        else -> "Pausa para pensar"
    }

@Composable
private fun MenuDoHistorico(ambiente: Ambiente, navegador: Navegador, periodo: Periodo) {
    var aberto by remember { mutableStateOf(false) }
    val pdf =
        rememberLauncherForActivityResult(CreateDocument("application/pdf")) {
            if (it != null) ambiente.historico.exportar(periodo, it.toString(), true)
        }
    val csv =
        rememberLauncherForActivityResult(CreateDocument("text/csv")) {
            if (it != null) ambiente.historico.exportar(periodo, it.toString(), false)
        }
    val arquivo = "foca_ai_historico_${periodo.inicio()}"
    Box {
        IconButton({ aberto = true }) { Icon(Icons.Rounded.MoreVert, "Mais opções") }
        DropdownMenu(aberto, { aberto = false }) {
            listOf(
                    "Diário e observações" to { navegador.ir("diario") },
                    "Exportar PDF" to { pdf.launch("$arquivo.pdf") },
                    "Exportar planilha" to { csv.launch("$arquivo.csv") },
                )
                .forEach { (nome, acao) ->
                    DropdownMenuItem(
                        text = { Text(nome, Modifier.padding(end = 12.dp)) },
                        onClick = {
                            aberto = false
                            acao()
                        },
                    )
                }
        }
    }
}
