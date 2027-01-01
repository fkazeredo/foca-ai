package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Tudo
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.item.Grupo
import com.fksoftwares.focaai.domain.item.Item
import com.fksoftwares.focaai.domain.item.TipoDeItem
import java.time.LocalDate
import java.time.LocalTime

/** O que está em aberto, dividido por grupo e por tipo. */
@Composable
fun TudoTela(ambiente: Ambiente, navegador: Navegador, grupoInicial: String?) {
    var grupo by rememberSaveable {
        mutableStateOf(grupoInicial?.let { Grupo.valueOf(it) } ?: Grupo.FAZER)
    }
    LifecycleResumeEffect(ambiente) {
        ambiente.tudo.carregar()
        onPauseOrDispose {}
    }
    val tudo = ambiente.tudo.estado().observar() ?: return
    PaginaDeAba(t(R.string.tudo), navegador) {
        item(key = "grupos") {
            AbasDeslizantes(
                Grupo.entries.map { it to it.nome() },
                grupo,
                Modifier.alvo("grupos"),
            ) {
                grupo = it
            }
        }
        if (grupo == Grupo.FAZER) anotadas(tudo, ambiente)
        val abertos =
            grupo.tipos().associateWith { emAberto(it, tudo) }.filterValues { it.isNotEmpty() }
        abertos.forEach { (tipo, itens) -> doTipo(tipo, itens, tudo, navegador) }
        if (abertos.isEmpty()) item(key = "vazio-$grupo") { NadaNoGrupo(grupo, navegador) }
    }
}

private fun LazyListScope.anotadas(tudo: Tudo, ambiente: Ambiente) {
    if (tudo.distracoes.isEmpty()) return
    item(key = "titulo-anotadas") { Secao(t(R.string.anotado_durante_o_foco)) }
    item(key = "anotadas") {
        GrupoDeLinhas(tudo.distracoes) { anotacao ->
            Linha(
                anotacao.texto().texto(),
                fim = {
                    BotaoDeTexto(t(R.string.virar_tarefa)) {
                        ambiente.tudo.virarTarefa(anotacao.id())
                    }
                    IconButton({ ambiente.tudo.descartarDistracao(anotacao.id()) }) {
                        Icon(Icons.Rounded.Close, t(R.string.descartar_x, anotacao.texto().texto()))
                    }
                },
            )
        }
    }
}

private fun emAberto(tipo: TipoDeItem, tudo: Tudo): List<Item> =
    tudo.itens
        .filter {
            it.tipo() == tipo && (it.plano().repete() || it.aberto(tudo.hoje) || it.fora(tudo.hoje))
        }
        .sortedWith(
            compareBy(
                { it.plano().rotina().isPresent },
                { it.plano().quando().dia().orElse(LocalDate.MAX) },
                { it.plano().quando().hora().orElse(LocalTime.MAX) },
            )
        )

/** Só aqui os tipos do grupo aparecem vazios, para dizer o que cabe nele. */
@Composable
private fun NadaNoGrupo(grupo: Grupo, navegador: Navegador) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Apoio(t(R.string.nada_aqui_ainda_o_que_cabe))
        GrupoDeLinhas(grupo.tipos()) { tipo ->
            Linha(
                tipo.nome(),
                detalhe = tipo.explicacao(),
                aoTocar = { navegador.ir("anotar/tipo/$tipo") },
                inicio = { Selo(tipo.icone(), tipo.par()) },
            )
        }
    }
}

private fun LazyListScope.doTipo(
    tipo: TipoDeItem,
    itens: List<Item>,
    tudo: Tudo,
    navegador: Navegador,
) {
    item(key = "titulo-$tipo") { Secao(tipo.nome()) }
    item(key = "tipo-$tipo") {
        GrupoDeLinhas(itens) { item ->
            val doDia = ItemDoDia(item, item.plano().quando().dia().orElse(tudo.hoje))
            Linha(
                item.titulo(),
                detalhe = (listOf(quando(item, tudo)) + doDia.detalhes()).joinToString(", "),
                aoTocar = { navegador.ir("item/${item.id()}/${diaParaAbrir(item, tudo)}") },
                fim = { Seta() },
            )
        }
    }
}

private fun diaParaAbrir(item: Item, tudo: Tudo): LocalDate =
    if (item.plano().repete()) tudo.hoje else item.plano().quando().dia().orElse(tudo.hoje)

@Composable
private fun quando(item: Item, tudo: Tudo): String {
    val quando = item.plano().quando()
    val hora = quando.hora().orElse(null)?.texto()
    val dia =
        when {
            item.plano().rotina().isPresent -> tudo.nomeDaRotina(item) ?: t(R.string.rotina)
            quando.recorrencia().repete() -> quando.recorrencia().texto()
            else -> quando.dia().orElse(null)?.curto() ?: t(R.string.sem_data)
        }
    return listOfNotNull(dia, hora).joinToString(", ")
}
