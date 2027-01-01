package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Savings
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Guardados
import com.fksoftwares.focaai.application.port.`in`.Guardados.Parte
import com.fksoftwares.focaai.domain.decisao.ComprasEmEspera
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import java.time.LocalDateTime

@Composable
private fun Parte.nome(): String =
    when (this) {
        Parte.LISTAS -> t(R.string.listas)
        Parte.IDEIAS -> t(R.string.ideias)
        Parte.SEM_DATA -> t(R.string.sem_data)
        Parte.DESEJOS -> t(R.string.desejos)
    }

private val Parte.icone: ImageVector
    get() =
        when (this) {
            Parte.LISTAS -> Icons.AutoMirrored.Rounded.FormatListBulleted
            Parte.IDEIAS -> Icons.Rounded.Lightbulb
            Parte.SEM_DATA -> Icons.Rounded.Inbox
            Parte.DESEJOS -> Icons.Rounded.Savings
        }

private val VaoDoBotao = 8.dp

/** Com letra grande, quatro lado a lado cortariam os nomes. */
private const val LETRA_GRANDE = 1.2f

/** Os quatro ficam sempre no mesmo lugar, mesmo vazios: é assim que se descobre que existem. */
@Composable
fun BotoesDoGuardado(guardados: Guardados?, navegador: Navegador) {
    val porLinha = if (LocalDensity.current.fontScale > LETRA_GRANDE) 2 else Parte.entries.size
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 10.dp).alvo("guardados"),
        horizontalArrangement = Arrangement.spacedBy(VaoDoBotao),
        verticalArrangement = Arrangement.spacedBy(VaoDoBotao),
        maxItemsInEachRow = porLinha,
    ) {
        Parte.entries.forEach { parte ->
            BotaoDoGuardado(parte, guardados?.quantos(parte) ?: 0, Modifier.weight(1f)) {
                navegador.ir("guardados/$parte")
            }
        }
    }
}

@Composable
private fun BotaoDoGuardado(
    parte: Parte,
    quantos: Int,
    modifier: Modifier,
    aoTocar: () -> Unit,
) =
    Surface(
        aoTocar,
        modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 2.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(parte.icone, null, Modifier.size(20.dp))
                if (quantos > 0)
                    Text("$quantos", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            Text(
                parte.nome(),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }

/** O que cabe em cada parte, para quem abre uma vazia, e o botão de anotar nela. */
private class Convite(val vazio: String, val explicacao: String, val acao: String, val rota: String)

@Composable
private fun Parte.convite(): Convite =
    when (this) {
        Parte.LISTAS ->
            Convite(
                t(R.string.nenhuma_lista_aberta),
                t(R.string.mercado_mala_ou_qualquer_coisa_para),
                t(R.string.nova_lista),
                "anotar/tipo/LISTA",
            )
        Parte.IDEIAS ->
            Convite(
                t(R.string.nenhuma_ideia_guardada),
                t(R.string.um_registro_para_nao_esquecer_nao),
                t(R.string.anotar_uma_ideia),
                "anotar/tipo/IDEIA",
            )
        Parte.SEM_DATA ->
            Convite(
                t(R.string.nada_sem_data),
                t(R.string.tarefas_que_ainda_nao_tem_dia),
                t(R.string.anotar_uma_tarefa),
                "anotar/$SEM_DATA",
            )
        Parte.DESEJOS ->
            Convite(
                t(R.string.nenhum_desejo_em_espera),
                t(R.string.o_que_voce_pensa_em_comprar),
                t(R.string.pensar_em_uma_compra),
                "calma/nova/COMPRAR/",
            )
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
        val convite = parte.convite()
        val anotar = { navegador.ir(convite.rota) }
        if (guardados.quantos(parte) == 0) {
            Vazio(convite.vazio, convite.explicacao, convite.acao, anotar)
            return@PaginaInterna
        }
        val itens = guardados.itens(parte)
        when (parte) {
            Parte.LISTAS -> itens.forEach { ListaAberta(it, ambiente, navegador) }
            Parte.IDEIAS -> ItensGuardados(itens, navegador)
            Parte.SEM_DATA -> {
                Distracoes(guardados, ambiente)
                ItensGuardados(itens, navegador)
            }
            Parte.DESEJOS -> Desejos(guardados.desejos(), navegador)
        }
        BotaoSuave(convite.acao, Modifier.fillMaxWidth(), aoTocar = anotar)
    }
}

/** Só o nome e a data. O preço e um botão de comprar trariam a vontade de volta. */
@Composable
private fun Desejos(compras: ComprasEmEspera, navegador: Navegador) {
    val quantas = compras.todas().size
    Apoio(
        if (quantas > ComprasEmEspera.LIMITE) t(R.string.x_em_espera_o_app_pergunta, quantas)
        else t(R.string.x_de_x_em_espera_o, quantas, ComprasEmEspera.LIMITE)
    )
    GrupoDeLinhas(compras.todas()) { compra ->
        Linha(
            compra.resumo(),
            detalhe = compra.situacao(compra.fase(LocalDateTime.now())),
            aoTocar = { navegador.ir("decisao/${compra.id()}") },
            fim = { Seta() },
        )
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
