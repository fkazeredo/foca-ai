package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Guardados
import com.fksoftwares.focaai.application.port.`in`.Guardados.Parte
import com.fksoftwares.focaai.domain.dia.ItemDoDia

@Composable
private fun Parte.nome(): String =
    when (this) {
        Parte.LISTAS -> t(R.string.listas)
        Parte.IDEIAS -> t(R.string.ideias)
        Parte.SEM_DATA -> t(R.string.sem_data)
    }

private val Parte.icone: ImageVector
    get() =
        when (this) {
            Parte.LISTAS -> Icons.AutoMirrored.Rounded.FormatListBulleted
            Parte.IDEIAS -> Icons.Rounded.Lightbulb
            Parte.SEM_DATA -> Icons.Rounded.Inbox
        }

private val VaoDoBotao = 6.dp
private val LadoDoBotao = 8.dp
private val VaoDoIcone = 4.dp
private val IconeDoBotao = 18.dp

/** Os botões dividem a linha conforme o nome de cada um: partes iguais cortariam o mais comprido. */
@Composable
private fun larguraDoBotao(texto: String): Float {
    val nome =
        rememberTextMeasurer().measure(texto, MaterialTheme.typography.labelMedium).size.width
    val resto = LadoDoBotao * 2 + IconeDoBotao + VaoDoIcone
    return nome + with(LocalDensity.current) { resto.toPx() }
}

/** Um botão para cada parte que tem algo. Sem nada guardado, não ocupa lugar nenhum. */
@Composable
fun BotoesDoGuardado(guardados: Guardados, navegador: Navegador) {
    val partes = Parte.entries.filter { guardados.quantos(it) > 0 }
    if (partes.isEmpty()) return
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 10.dp).alvo("guardados"),
        horizontalArrangement = Arrangement.spacedBy(VaoDoBotao),
        verticalArrangement = Arrangement.spacedBy(VaoDoBotao),
    ) {
        partes.forEach { parte ->
            val texto = "${parte.nome()} ${guardados.quantos(parte)}"
            Surface(
                { navegador.ir("guardados/$parte") },
                Modifier.weight(larguraDoBotao(texto)),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Row(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = LadoDoBotao),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(VaoDoIcone, Alignment.CenterHorizontally),
                ) {
                    Icon(parte.icone, null, Modifier.size(IconeDoBotao))
                    Text(
                        texto,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** O que a linha do tempo não mostra, aberto por um botão de Hoje. */
@Composable
fun GuardadosTela(ambiente: Ambiente, navegador: Navegador, parte: Parte) {
    LifecycleResumeEffect(ambiente) {
        ambiente.guardados.carregar()
        onPauseOrDispose {}
    }
    val guardados = ambiente.guardados.estado().observar()
    PaginaInterna(parte.nome(), navegador::voltar) {
        if (guardados == null) return@PaginaInterna
        if (guardados.quantos(parte) == 0) Apoio(t(R.string.nada_guardado_aqui_agora))
        val itens = guardados.itens(parte)
        when (parte) {
            Parte.LISTAS -> itens.forEach { ListaAberta(it, ambiente, navegador) }
            Parte.IDEIAS -> ItensGuardados(itens, navegador)
            Parte.SEM_DATA -> {
                Distracoes(guardados, ambiente)
                ItensGuardados(itens, navegador)
            }
        }
    }
}

/** Marcar um item não exige abrir a lista. */
@Composable
private fun ListaAberta(lista: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    Secao(lista.titulo())
    GrupoDeLinhas(listOf(lista)) {
        Linha(
            diaMarcado(it) ?: t(R.string.sem_dia_marcado),
            detalhe = it.detalhes().joinToString(", "),
            aoTocar = { navegador.ir(it.rota()) },
            fim = { Seta() },
        )
    }
    Etapas(lista) { ambiente.guardados.alternar(lista, it) }
    BotaoDeTexto(lista.tipo().verbo()) { ambiente.guardados.concluir(lista) }
}

@Composable
private fun diaMarcado(item: ItemDoDia): String? =
    item.plano().quando().dia().orElse(null)?.curto()

@Composable
private fun ItensGuardados(itens: List<ItemDoDia>, navegador: Navegador) {
    if (itens.isEmpty()) return
    GrupoDeLinhas(itens) { item ->
        Linha(
            item.titulo(),
            detalhe =
                (listOfNotNull(item.descricao().ifEmpty { null }) + item.detalhes())
                    .joinToString(", "),
            aoTocar = { navegador.ir(item.rota()) },
            inicio = { Selo(item.tipo().icone(), item.tipo().par()) },
            fim = { Seta() },
        )
    }
}

/** O que passou pela cabeça durante o foco, à espera de virar tarefa ou de ir embora. */
@Composable
private fun Distracoes(guardados: Guardados, ambiente: Ambiente) {
    if (guardados.distracoes().isEmpty()) return
    Secao(t(R.string.anotado_durante_o_foco))
    GrupoDeLinhas(guardados.distracoes()) { anotacao ->
        Linha(
            anotacao.texto().texto(),
            fim = {
                BotaoDeTexto(t(R.string.virar_tarefa)) {
                    ambiente.guardados.virarTarefa(anotacao.id())
                }
                IconButton({ ambiente.guardados.descartarDistracao(anotacao.id()) }) {
                    Icon(Icons.Rounded.Close, t(R.string.descartar_x, anotacao.texto().texto()))
                }
            },
        )
    }
}
