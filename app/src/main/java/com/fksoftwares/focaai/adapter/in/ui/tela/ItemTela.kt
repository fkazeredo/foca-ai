package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.item.Passo
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalDate

/** Um item aberto: o que fazer com ele vem primeiro, os detalhes depois. */
@Composable
fun ItemTela(ambiente: Ambiente, navegador: Navegador, id: String, dia: LocalDate) {
    LaunchedEffect(id, dia) { ambiente.item.abrir(Id.de(id), dia) }
    val item = ambiente.item.aberto().observar()?.takeIf { it.id().valor() == id }
    PaginaInterna(
        item?.tipo()?.nome().orEmpty(),
        navegador::voltar,
        acoes = {
            if (item != null)
                IconButton({ navegador.ir("anotar/editar/$id") }) {
                    Icon(Icons.Rounded.Edit, "Editar")
                }
        },
    ) {
        if (item == null) return@PaginaInterna
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Selo(item.tipo().icone(), item.tipo().par())
            Column(Modifier.weight(1f)) {
                Text(item.titulo(), style = MaterialTheme.typography.headlineSmall)
                Apoio((listOf(quando(item)) + item.detalhes()).joinToString(", "))
            }
        }
        val levar = item.item().plano().detalhes().levar()
        if (levar.isNotEmpty()) Apoio("Levar: $levar")
        if (item.aberto()) Aberto(item, ambiente, navegador) else Respondido(item, ambiente)
        Excluir(
            "Excluir",
            if (item.item().plano().repete()) "Sai de todos os dias. O que já foi feito continua no histórico."
            else "O que já foi feito continua no histórico.",
        ) {
            ambiente.item.excluir(item.id(), navegador::voltar)
        }
    }
}

private fun quando(item: ItemDoDia): String {
    val quando = item.item().plano().quando()
    val hora = item.comeca().map { it.hora() }.orElse(null)
    return when {
        quando.dia().isEmpty -> "Sem data"
        hora == null -> "${item.dia().curto()}, quando der"
        else -> "${item.comeca().get().toLocalDate().curto()} às $hora"
    }
}

@Composable
private fun Respondido(item: ItemDoDia, ambiente: Ambiente) {
    Cartao {
        Text(
            (if (item.feito()) "Feito" else "Pulado") +
                item.respondidoEm().map { " às ${it.hora()}" }.orElse(""),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    BotaoSuave("Reabrir", Modifier.fillMaxWidth()) {
        ambiente.item.reabrir(item) { ambiente.item.abrir(item.id(), item.dia()) }
    }
}

@Composable
private fun Aberto(item: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    var adiando by remember { mutableStateOf(false) }
    val pedirNotificacao = pedidoDeNotificacao()
    val pista = item.item().pista(item.dia())
    if (pista.isNotEmpty())
        Destaque {
            Text("Você parou aqui", style = MaterialTheme.typography.labelMedium)
            Text(pista, style = MaterialTheme.typography.titleMedium)
        }
    Etapas(item) { ambiente.item.alternarEtapa(item, it) }
    if (item.tipo().aceitaFoco()) {
        BotaoPrincipal("Começar", Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow) {
            pedirNotificacao()
            ambiente.foco.comecar(item, MetodoDeFoco.INICIO) { navegador.trocar("foco") }
        }
        BotaoSuave(item.tipo().verbo(), Modifier.fillMaxWidth()) {
            ambiente.item.concluir(item, navegador::voltar)
        }
        BotaoSuave("Destravar", Modifier.fillMaxWidth()) {
            navegador.ir("travado/${item.id()}/${item.dia()}")
        }
    } else
        BotaoPrincipal(item.tipo().verbo(), Modifier.fillMaxWidth()) {
            ambiente.item.concluir(item, navegador::voltar)
        }
    if (item.comeca().isPresent)
        BotaoDeTexto("Mudar a hora") { adiando = true }
    if (item.item().plano().repete())
        BotaoDeTexto("Pular só hoje") { ambiente.item.pular(item, navegador::voltar) }
    Chamadas(item)
    if (adiando)
        DialogoDeAdiar(item, { adiando = false }) { acao, recado ->
            adiando = false
            ambiente.item.adiar(item, acao, recado, navegador::voltar)
        }
}

@Composable
fun Etapas(item: ItemDoDia, aoAlternar: (Int) -> Unit) {
    val etapas = item.item().etapas(item.dia()).todas()
    if (etapas.isEmpty()) return
    GrupoDeLinhas(etapas.withIndex().toList()) { (indice, etapa) ->
        Linha(
            etapa.texto(),
            riscado = etapa.feita(),
            inicio = {
                CirculoDeConcluir(etapa.feita(), etapa.texto()) { aoAlternar(indice) }
            },
        )
    }
}

/** A hora de cada chamada, para não haver surpresa. */
@Composable
private fun Chamadas(item: ItemDoDia) {
    val chamadas = item.item().chamadas(item.dia())
    if (chamadas.isEmpty()) return
    Secao("Como o app vai chamar")
    val toca = item.item().plano().aviso().toca()
    GrupoDeLinhas(chamadas) { chamada ->
        Linha(
            explicacao(chamada.passo(), toca),
            fim = {
                Text(chamada.quando().hora(), style = MaterialTheme.typography.labelLarge)
            },
        )
    }
    Apoio("Respondeu, ele para na hora.")
}

private fun explicacao(passo: Passo, toca: Boolean): String =
    when (passo) {
        Passo.VESPERA -> "Um lembrete na véspera"
        Passo.PREPARAR -> "Hora de se arrumar"
        Passo.SAIR -> if (toca) "Hora de sair, com alarme" else "Hora de sair"
        Passo.ABERTURA -> if (toca) "Alarme em tela cheia" else "Notificação"
        Passo.PERGUNTA -> "Pergunta se deu certo"
        Passo.INSISTENCIA -> "Abre um cartão na tela"
        Passo.NA_BARRA -> "Fica na barra, sem tocar"
        else -> "Uma última chance no dia"
    }

@Composable
fun Excluir(texto: String, explicacao: String, aoConfirmar: () -> Unit) {
    var confirmando by remember { mutableStateOf(false) }
    BotaoDeTexto(texto, perigo = true) { confirmando = true }
    if (confirmando)
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("$texto?") },
            text = { Text(explicacao) },
            confirmButton = {
                BotaoDeTexto("Excluir", perigo = true) {
                    confirmando = false
                    aoConfirmar()
                }
            },
            dismissButton = { BotaoDeTexto("Manter") { confirmando = false } },
        )
}
