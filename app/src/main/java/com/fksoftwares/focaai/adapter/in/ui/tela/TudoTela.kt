package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    PaginaDeAba(t(R.string.tudo), acoes = { BotaoEAgora(navegador) }) {
        item(key = "grupos") {
            ScrollableTabRow(
                grupo.ordinal,
                Modifier.alvo("grupos"),
                containerColor = Color.Transparent,
                edgePadding = 0.dp,
            ) {
                Grupo.entries.forEach {
                    Tab(it == grupo, { grupo = it }, text = { NomeDaAba(it.nome()) })
                }
            }
        }
        if (grupo == Grupo.FAZER) anotadas(tudo, ambiente)
        grupo.tipos().forEach { tipo -> doTipo(tipo, tudo, navegador) }
    }
}

/** A aba calcula a largura pela maior palavra: sem espaço de quebra, ela conta o nome inteiro. */
@Composable
private fun NomeDaAba(nome: String) =
    Text(nome.replace(' ', '\u00A0'), maxLines = 1, softWrap = false)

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

private fun LazyListScope.doTipo(tipo: TipoDeItem, tudo: Tudo, navegador: Navegador) {
    val itens =
        tudo.itens
            .filter { it.tipo() == tipo && (it.plano().repete() || it.aberto(tudo.hoje)) }
            .sortedWith(
                compareBy(
                    { it.plano().rotina().isPresent },
                    { it.plano().quando().dia().orElse(LocalDate.MAX) },
                    { it.plano().quando().hora().orElse(LocalTime.MAX) },
                )
            )
    item(key = "titulo-$tipo") { Secao(tipo.nome()) }
    item(key = "tipo-$tipo") {
        if (itens.isEmpty())
            Linha(
                t(R.string.nada_aqui_ainda),
                detalhe = tipo.explicacao(),
                aoTocar = { navegador.ir("anotar/tipo/$tipo") },
                inicio = { Selo(tipo.icone(), tipo.par()) },
            )
        else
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
            else -> quando.data().orElse(null)?.curto() ?: t(R.string.sem_data)
        }
    return listOfNotNull(dia, hora).joinToString(", ")
}
