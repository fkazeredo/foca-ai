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
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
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
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro.*
import java.time.LocalDate

/** O lado "Já foi" da agenda. */
@Composable
fun HistoricoTela(
    ambiente: Ambiente,
    navegador: Navegador,
    topo: LazyListScope.() -> Unit,
) {
    var tamanho by rememberSaveable { mutableStateOf(Tamanho.SEMANA) }
    var dia by rememberSaveable { mutableStateOf(LocalDate.now()) }
    val periodo = Periodo.de(tamanho, dia)
    LifecycleResumeEffect(ambiente, tamanho, dia) {
        ambiente.historico.carregar(periodo)
        onPauseOrDispose {}
    }
    val panorama = ambiente.historico.panorama().observar() ?: return
    val sugestoes = ambiente.historico.sugestoes().observar().orEmpty()
    PaginaDeAba(
        t(R.string.agenda),
        navegador,
        acoes = {
            Lupa(navegador)
            MenuDoHistorico(ambiente, navegador, periodo)
        },
    ) {
        topo()
        item(key = "modo") {
            Segmentos(
                listOf(
                    Tamanho.DIA to t(R.string.dia),
                    Tamanho.SEMANA to t(R.string.semana),
                    Tamanho.MES to t(R.string.mes),
                ),
                tamanho,
            ) {
                tamanho = it
            }
        }
        item(key = "periodo") {
            SetasDoPeriodo(periodo) { dia = it }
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

/** Volta e avança um período por vez, sem passar de hoje. */
@Composable
fun SetasDoPeriodo(periodo: Periodo, aoMudar: (LocalDate) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton({ aoMudar(periodo.anterior().inicio()) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, t(R.string.periodo_anterior))
        }
        Text(
            nome(periodo),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        IconButton(
            { aoMudar(periodo.seguinte().inicio()) },
            enabled = periodo.fim() < LocalDate.now(),
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, t(R.string.periodo_seguinte))
        }
    }
}

@Composable
private fun nome(periodo: Periodo): String =
    when (periodo.tamanho()) {
        Tamanho.DIA -> periodo.inicio().curto()
        Tamanho.SEMANA ->
            if (periodo.contem(LocalDate.now())) t(R.string.esta_semana)
            else t(R.string.de_um_dia_a_outro, periodo.inicio().curto(), periodo.fim().curto())
        Tamanho.MES -> periodo.inicio().mes()
        Tamanho.ANO -> "${periodo.inicio().year}"
    }

@Composable
private fun TempoEmFoco(panorama: Panorama) {
    Cartao(Modifier.alvo("grafico")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Apoio(t(R.string.tempo_em_foco), Modifier.weight(1f))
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
            val descricao = t(R.string.foco_do_dia, dia.curto(), duracao(minutos[indice]))
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) {
                    contentDescription = descricao
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (semana)
                    Text(
                        if (minutos[indice] == 0L) "" else minutosCurtos(minutos[indice]),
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
                        dia.dayOfWeek.letra(),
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
        Numero(panorama.quantos(FEITO), t(R.string.feitos), Modifier.weight(1f))
        Numero(panorama.quantos(PULADO), t(R.string.pulados), Modifier.weight(1f))
        Numero(panorama.quantos(ADIAMENTO), t(R.string.adiados), Modifier.weight(1f))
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
            t(
                R.string.estimativa_sugerida,
                sugestao.titulo(),
                sugestao.minutosEstimados(),
                sugestao.minutosReais(),
                sugestao.amostras(),
            ),
            style = MaterialTheme.typography.titleSmall,
        )
        BotaoSuave(t(R.string.usar_x_min, sugestao.minutosReais()), aoTocar = aoUsar)
    }
}

private fun LazyListScope.registros(panorama: Panorama) {
    val feriados = panorama.feriados().associateBy { it.dia() }
    val registrosPorDia = panorama.registros().groupBy { it.dia() }
    val dias = (registrosPorDia.keys + feriados.keys).sortedDescending()
    if (dias.isEmpty())
        item(key = "vazio") {
            Vazio(
                t(R.string.nada_registrado_aqui),
                t(R.string.quando_voce_concluir_algo_ou_usar),
            )
        }
    dias.forEach { dia ->
        item(key = "titulo-$dia") { Secao(dia.curto()) }
        feriados[dia]?.let { feriado ->
            item(key = "feriado-$dia") {
                GrupoDeLinhas(listOf(feriado)) {
                    Linha(
                        it.chamado(),
                        detalhe = t(R.string.feriado).takeIf { _ -> it.nome().isNotEmpty() },
                        inicio = { Selo(Icons.Rounded.BeachAccess, cores.destaque) },
                    )
                }
            }
        }
        registrosPorDia[dia]?.let { registros ->
            item(key = "dia-$dia") { GrupoDeLinhas(registros) { LinhaDeRegistro(it) } }
        }
    }
}

@Composable
private fun LinhaDeRegistro(registro: Registro) {
    val (icone, par) =
        when (registro.tipo()) {
            FEITO -> Icons.Rounded.Check to cores.rotina
            INICIADO -> Icons.Rounded.PlayArrow to cores.tarefa
            ABANDONADO -> Icons.Rounded.Close to cores.compra
            PULADO -> Icons.Rounded.SkipNext to cores.compra
            FOCO -> Icons.Rounded.Timer to cores.tarefa
            DESCANSO -> Icons.Rounded.Coffee to cores.tarefa
            ADIAMENTO -> Icons.Rounded.Snooze to cores.alarme
            DISTRACAO -> Icons.Rounded.Edit to cores.alarme
            SAIDA -> Icons.AutoMirrored.Rounded.DirectionsWalk to cores.compromisso
            DECISAO_ADIADA,
            DECISAO_DESCARTADA,
            DECISAO_FEITA,
            PAUSA -> Icons.Rounded.Air to cores.tarefa
            else -> Icons.Rounded.ShoppingBag to cores.compra
        }
    val detalhe = detalhe(registro)
    Linha(
        registro.titulo().ifEmpty { detalhe },
        detalhe = detalhe.takeIf { registro.titulo().isNotEmpty() },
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

@Composable
private fun detalhe(registro: Registro): String =
    when (registro.tipo()) {
        FEITO -> t(R.string.feito)
        PULADO -> t(R.string.pulado)
        INICIADO -> t(R.string.iniciado)
        ABANDONADO -> t(R.string.abandonado)
        FOCO -> t(R.string.x_de_foco, duracao(registro.segundos() / 60))
        DESCANSO -> t(R.string.x_de_descanso, duracao(registro.segundos() / 60))
        ADIAMENTO -> t(R.string.adiado)
        DISTRACAO -> t(R.string.anotado_para_depois)
        SAIDA -> t(R.string.saida_gastou_x, registro.valor().texto())
        COMPRA_ADIADA -> t(R.string.compra_adiada)
        COMPRA_DESCARTADA -> t(R.string.desistiu_da_compra)
        COMPRA_FEITA ->
            if (registro.valor().positivo()) registro.valor().texto() else t(R.string.comprado)
        DECISAO_ADIADA -> t(R.string.decisao_adiada)
        DECISAO_DESCARTADA -> t(R.string.decidiu_nao_fazer)
        DECISAO_FEITA -> t(R.string.decidiu_fazer)
        else -> t(R.string.pausa_para_pensar)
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
    val arquivo = t(R.string.arquivo_do_historico, periodo.inicio().toString())
    Box {
        IconButton({ aberto = true }) { Icon(Icons.Rounded.MoreVert, t(R.string.mais_opcoes)) }
        DropdownMenu(aberto, { aberto = false }) {
            listOf(
                    t(R.string.diario_e_observacoes) to { navegador.ir("diario") },
                    t(R.string.exportar_pdf) to { pdf.launch("$arquivo.pdf") },
                    t(R.string.exportar_planilha) to { csv.launch("$arquivo.csv") },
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

/** Cabe embaixo de uma coluna do gráfico: 45m, 1h, 1h35. */
@Composable
private fun minutosCurtos(minutos: Long) =
    when {
        minutos < 60 -> t(R.string.minutos_no_grafico, minutos)
        else -> duracao(minutos)
    }
