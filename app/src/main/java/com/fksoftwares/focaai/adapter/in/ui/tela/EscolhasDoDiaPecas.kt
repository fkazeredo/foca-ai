package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.DiaAberto
import com.fksoftwares.focaai.application.port.`in`.EscolhasDoDia
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.shared.Feriado
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.Madrugada
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** O dia enquanto a pessoa escolhe. Nada é gravado antes de salvar. */
@Stable
class DiaEmEdicao(
    rotinas: List<String>,
    fora: List<String>,
    horas: Map<String, LocalDateTime>,
    mudancas: Map<String, LocalDate>,
) {
    var rotinas by mutableStateOf(rotinas)
    var fora by mutableStateOf(fora)
    var horas by mutableStateOf(horas)
    var mudancas by mutableStateOf(mudancas)

    fun escolhas(feriado: Feriado?) =
        EscolhasDoDia(
            feriado,
            rotinas.map { Id.de(it) }.toSet(),
            fora.map { Id.de(it) }.toSet(),
            horas.mapKeys { Id.de(it.key) },
            mudancas.mapKeys { Id.de(it.key) },
        )

    fun entra(id: String) = id !in fora && id !in mudancas

    fun marcar(id: String, sim: Boolean) {
        fora = if (sim) fora - id else fora + id
        mudancas = mudancas - id
    }

    companion object {
        fun de(dia: DiaAberto): DiaEmEdicao {
            val escolhas = dia.escolhas()
            return DiaEmEdicao(
                escolhas.rotinas().map { it.valor() },
                escolhas.fora().map { it.valor() },
                escolhas.horas().mapKeys { it.key.valor() },
                mapOf(),
            )
        }

        private const val SEPARADOR = '|'

        private fun pares(mapa: Map<String, Any>) =
            ArrayList(mapa.map { "${it.key}$SEPARADOR${it.value}" })

        private fun <T> mapa(salvo: Any?, ler: (String) -> T): Map<String, T> =
            textos(salvo).associate {
                it.substringBefore(SEPARADOR) to ler(it.substringAfter(SEPARADOR))
            }

        private fun textos(salvo: Any?) = (salvo as List<*>).filterIsInstance<String>()

        /** Sobrevive a girar a tela e a ir até um item e voltar. */
        val Guardador: Saver<DiaEmEdicao, Any> =
            listSaver(
                save = {
                    listOf(
                        ArrayList(it.rotinas),
                        ArrayList(it.fora),
                        pares(it.horas),
                        pares(it.mudancas),
                    )
                },
                restore = {
                    DiaEmEdicao(
                        textos(it[0]),
                        textos(it[1]),
                        mapa(it[2], LocalDateTime::parse),
                        mapa(it[3], LocalDate::parse),
                    )
                },
            )
    }
}

/** O dia, relido sempre que a tela volta. Nulo só até a primeira leitura. */
@Composable
fun diaAberto(ambiente: Ambiente, data: LocalDate): MutableState<DiaAberto?> {
    val dia = remember(data) { mutableStateOf<DiaAberto?>(null) }
    LifecycleResumeEffect(data) {
        ambiente.dia.abrir(data) { dia.value = it }
        onPauseOrDispose {}
    }
    return dia
}

/** Atalhos para o dia seguir as rotinas de um sábado ou de um domingo. */
@Composable
fun ComoFimDeSemana(dia: DiaAberto, edicao: DiaEmEdicao) {
    if (dia.rotinas().isEmpty()) return
    fun rotinasDe(outro: DayOfWeek) = dia.comoEm(outro).map { it.valor() }
    var como by remember { mutableStateOf<DayOfWeek?>(null) }
    val escolhido = como?.takeIf { rotinasDe(it).toSet() == edicao.rotinas.toSet() }
    Secao(t(R.string.usar_as_rotinas_de))
    Segmentos(
        listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY).map { it to it.nome() },
        escolhido,
    ) {
        como = it
        edicao.rotinas = rotinasDe(it)
    }
}

/** As rotinas e os itens de uma data, cada um com a sua caixa. */
@Composable
fun EscolhasDoDiaLista(dia: DiaAberto, edicao: DiaEmEdicao, navegador: Navegador) {
    var tocado by remember { mutableStateOf<ItemDoDia?>(null) }
    if (dia.rotinas().isNotEmpty()) {
        Secao(t(R.string.rotinas_deste_dia))
        GrupoDeLinhas(dia.rotinas()) { rotina ->
            val id = rotina.id().valor()
            val marcada = id in edicao.rotinas
            fun alternar() {
                edicao.rotinas = if (marcada) edicao.rotinas - id else edicao.rotinas + id
            }
            Linha(
                rotina.nome().texto(),
                detalhe = rotina.dias().daRotina(),
                aoTocar = ::alternar,
                inicio = { Caixa(marcada, rotina.nome().texto()) { alternar() } },
            )
        }
    }
    Secao(t(R.string.itens_do_dia))
    val itens = dia.itensCom(edicao.rotinas.map { Id.de(it) }.toSet())
    if (itens.isEmpty()) Apoio(t(R.string.nada_marcado_para_este_dia))
    else
        GrupoDeLinhas(itens.sortedBy { horaNoDia(it, edicao) }) { item ->
            ItemParaEscolher(item, dia, edicao) { tocado = item }
        }
    GrupoDeLinhas(listOf(dia.data())) { data ->
        Linha(
            t(R.string.adicionar_item_a_este_dia),
            aoTocar = { navegador.ir("anotar/dia/$data") },
            inicio = { Icon(Icons.Rounded.Add, null) },
        )
    }
    val semAviso = dia.remediosSemAviso(edicao.escolhas(null))
    if (semAviso.isNotEmpty())
        Destaque {
            Text(t(R.string.neste_dia_o_app_nao_vai, semAviso.joinToString(", ")))
        }
    tocado?.let { item -> SoNesteDia(item, edicao, navegador) { tocado = null } }
}

private fun horaNoDia(item: ItemDoDia, edicao: DiaEmEdicao): LocalDateTime =
    edicao.horas[item.id().valor()]
        ?: planejada(item)
        ?: item.dia().plusDays(3).atStartOfDay()

private fun planejada(item: ItemDoDia): LocalDateTime? =
    item.item().plano().quando().momento(item.dia()).orElse(null)

@Composable
private fun Caixa(marcada: Boolean, nome: String, aoMudar: () -> Unit) =
    Checkbox(
        marcada,
        { aoMudar() },
        Modifier.semantics { contentDescription = nome },
    )

@Composable
private fun ItemParaEscolher(
    item: ItemDoDia,
    dia: DiaAberto,
    edicao: DiaEmEdicao,
    aoTocar: () -> Unit,
) {
    val id = item.id().valor()
    val rotina = dia.rotinas().firstOrNull { it.id() == item.item().plano().rotina().orElse(null) }
    val vai = edicao.mudancas[id]
    val hora = edicao.horas[id] ?: planejada(item)
    Linha(
        item.titulo(),
        detalhe =
            when {
                vai != null -> t(R.string.vai_para_x, vai.curto())
                id in edicao.fora -> t(R.string.fora_deste_dia)
                else ->
                    listOfNotNull(
                            rotina?.nome()?.texto() ?: item.tipo().nome(),
                            if (hora != null && hora.toLocalDate() > item.dia())
                                t(R.string.x_na_madrugada_seguinte)
                            else null,
                        )
                        .joinToString(", ")
            },
        aoTocar = aoTocar,
        inicio = {
            Caixa(edicao.entra(id), item.titulo()) { edicao.marcar(id, !edicao.entra(id)) }
        },
        fim = {
            Text(
                hora?.hora() ?: t(R.string.sem_hora),
                style = MaterialTheme.typography.labelLarge,
            )
        },
    )
}

/** O que dá para mudar em um item sem mexer nos outros dias. */
@Composable
private fun SoNesteDia(
    item: ItemDoDia,
    edicao: DiaEmEdicao,
    navegador: Navegador,
    aoFechar: () -> Unit,
) {
    val id = item.id().valor()
    val hora = edicao.horas[id] ?: planejada(item)
    fun mudar(nova: LocalTime, madrugada: Boolean) {
        val quando =
            item.dia().plusDays(if (madrugada && Madrugada.pode(nova)) 1 else 0).atTime(nova)
        edicao.horas =
            if (quando == planejada(item)) edicao.horas - id else edicao.horas + (id to quando)
        edicao.marcar(id, true)
    }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(item.titulo(), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hora != null) {
                    val madrugada = hora.toLocalDate() > item.dia()
                    EscolhaDeHora(t(R.string.hora_so_neste_dia), hora.toLocalTime()) {
                        if (it != null) mudar(it, madrugada)
                    }
                    CaixaDeMadrugada(madrugada, hora.toLocalTime(), item.dia()) {
                        mudar(hora.toLocalTime(), it)
                    }
                }
                if (!item.item().plano().repete())
                    EscolhaDeDia(edicao.mudancas[id] ?: item.dia(), t(R.string.mudar_de_dia)) {
                        if (it == null || it == item.dia()) edicao.mudancas = edicao.mudancas - id
                        else {
                            edicao.fora = edicao.fora - id
                            edicao.mudancas = edicao.mudancas + (id to it)
                        }
                    }
                BotaoDeTexto(t(R.string.abrir)) {
                    aoFechar()
                    navegador.ir(item.rota())
                }
            }
        },
        confirmButton = { BotaoDeTexto(t(R.string.pronto), aoTocar = aoFechar) },
    )
}
