package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Tudo
import com.fksoftwares.focaai.domain.item.Item
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.rotina.Rotina
import java.time.LocalTime
import java.util.Optional

/** Conjuntos que se repetem. Vários podem valer no mesmo dia. */
@Composable
fun RotinasTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.tudo.carregar()
        onPauseOrDispose {}
    }
    var aberta by rememberSaveable { mutableStateOf<String?>(null) }
    val tudo = ambiente.tudo.estado().observar() ?: return
    PaginaDeAba(t(R.string.rotinas), navegador) {
        if (tudo.rotinas.isEmpty())
            item(key = "sem-rotinas") {
                Vazio(
                    t(R.string.monte_o_que_se_repete),
                    t(R.string.trabalho_cuidados_fim_de_semana_cada),
                    t(R.string.criar_rotina),
                ) {
                    navegador.ir("rotina-form")
                }
            }
        tudo.rotinas.forEachIndexed { indice, rotina ->
            val id = rotina.id().valor()
            item(key = "rotina-$id") {
                CartaoDaRotina(
                    rotina,
                    tudo,
                    id == aberta,
                    ambiente,
                    navegador,
                    if (indice == 0) Modifier.alvo("rotina") else Modifier,
                ) {
                    aberta = if (id == aberta) null else id
                }
            }
        }
        if (tudo.rotinas.isNotEmpty())
            item(key = "nova") {
                BotaoSuave(t(R.string.nova_rotina), Modifier.fillMaxWidth()) {
                    navegador.ir("rotina-form")
                }
            }
    }
}

/** Fechado, só o que ajuda a achar a rotina. Os itens aparecem ao tocar. */
@Composable
private fun CartaoDaRotina(
    rotina: Rotina,
    tudo: Tudo,
    aberta: Boolean,
    ambiente: Ambiente,
    navegador: Navegador,
    modifier: Modifier,
    aoTocar: () -> Unit,
) {
    val itens =
        tudo.itens
            .filter { it.plano().rotina() == Optional.of(rotina.id()) }
            .sortedBy {
                val quando = it.plano().quando()
                ordemNaRotina(quando.hora().orElse(null), quando.madrugada())
            }
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.animateContentSize()) {
            Cabecalho(rotina, itens.size, tudo, aberta, ambiente, aoTocar)
            if (aberta) ItensEAcoes(rotina, itens, tudo, navegador)
        }
    }
}

@Composable
private fun ItensEAcoes(
    rotina: Rotina,
    itens: List<Item>,
    tudo: Tudo,
    navegador: Navegador,
) {
    itens.forEach { item ->
        HorizontalDivider(
            Modifier.padding(horizontal = 18.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        ItemDaLista(item) { navegador.ir("item/${item.id()}/${tudo.hoje}") }
    }
    FlowRow(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
        BotaoDeTexto(t(R.string.editar_rotina)) { navegador.ir("rotina-form/${rotina.id()}") }
        BotaoDeTexto(t(R.string.duplicar_rotina)) {
            navegador.ir("rotina-form/${rotina.id()}/$DUPLICAR")
        }
    }
}

@Composable
private fun ItemDaLista(item: Item, aoTocar: () -> Unit) =
    Linha(
        item.titulo(),
        detalhe =
            detalheNaRotina(
                item.tipo(),
                item.plano().detalhes().minutos(),
                item.plano().quando().madrugada(),
            ),
        aoTocar = aoTocar,
        inicio = { Selo(item.tipo().icone(), item.tipo().par()) },
        fim = {
            Text(
                item.plano().quando().hora().orElse(null)?.texto() ?: t(R.string.sem_hora),
                style = MaterialTheme.typography.labelLarge,
            )
        },
    )

/** O tipo, quanto dura e se é de madrugada: sem isso, 1:00 depois de 23:00 confunde. */
@Composable
fun detalheNaRotina(tipo: TipoDeItem, minutos: Int, madrugada: Boolean): String =
    listOfNotNull(
            tipo.nome(),
            if (minutos > 0) duracao(minutos.toLong()) else null,
            if (madrugada) t(R.string.x_na_madrugada_seguinte) else null,
        )
        .joinToString(", ")

/** Na ordem em que o dia acontece: dormir à 1:00 é a última coisa, e não a primeira. */
fun ordemNaRotina(hora: LocalTime?, madrugada: Boolean): Int =
    when {
        hora == null -> Int.MAX_VALUE
        madrugada -> hora.toSecondOfDay() + 24 * 3600
        else -> hora.toSecondOfDay()
    }

@Composable
private fun Cabecalho(
    rotina: Rotina,
    quantos: Int,
    tudo: Tudo,
    aberta: Boolean,
    ambiente: Ambiente,
    aoTocar: () -> Unit,
) {
    val descricao = t(R.string.rotina_vale_hoje, rotina.nome().texto())
    Linha(
        rotina.nome().texto(),
        detalhe = "${rotina.dias().daRotina()}, ${contar(R.plurals.quantos_itens, quantos)}",
        aoTocar = aoTocar,
        inicio = {
            Icon(
                if (aberta) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                if (aberta) t(R.string.esconder) else t(R.string.mostrar),
            )
        },
        fim = {
            Switch(
                rotina.vale(tudo.hoje),
                { ambiente.tudo.ligarRotina(rotina.id(), tudo.hoje, it) },
                Modifier.semantics { contentDescription = descricao },
            )
        },
    )
}
