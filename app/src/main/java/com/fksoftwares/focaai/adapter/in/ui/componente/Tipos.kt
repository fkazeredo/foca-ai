package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.runtime.Composable
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.item.TipoDeItem

fun TipoDeItem.icone() =
    when (this) {
        TipoDeItem.TAREFA -> Icons.Rounded.CheckBox
        TipoDeItem.COMPROMISSO -> Icons.Rounded.Event
        TipoDeItem.MARCO -> Icons.Rounded.Flag
        TipoDeItem.LEMBRETE -> Icons.Rounded.Notifications
        TipoDeItem.CONTA -> Icons.Rounded.Payments
        TipoDeItem.REMEDIO -> Icons.Rounded.Medication
        TipoDeItem.LISTA -> Icons.AutoMirrored.Rounded.FormatListBulleted
        TipoDeItem.DESEJO -> Icons.Rounded.Savings
    }

@Composable
fun TipoDeItem.par(): Par =
    when (this) {
        TipoDeItem.TAREFA -> cores.tarefa
        TipoDeItem.COMPROMISSO -> cores.compromisso
        TipoDeItem.MARCO,
        TipoDeItem.REMEDIO -> cores.rotina
        TipoDeItem.LEMBRETE,
        TipoDeItem.CONTA -> cores.alarme
        TipoDeItem.LISTA,
        TipoDeItem.DESEJO -> cores.compra
    }

/** O que diferencia este item, em poucas palavras. */
fun ItemDoDia.detalhes(): List<String> {
    val campos = item().plano().detalhes()
    val etapas = item().etapas(dia())
    return listOfNotNull(
        campos.minutos().takeIf { it > 0 }?.let { duracao(it.toLong()) },
        sai().map { "Sair às ${it.hora()}" }.orElse(null),
        when {
            etapas.todas().isEmpty() -> null
            tipo() == TipoDeItem.LISTA -> "${etapas.feitas()} de ${etapas.todas().size} itens"
            else -> "${etapas.feitas()} de ${etapas.todas().size} etapas"
        },
        campos.prazo().map { "Até ${it.curto().lowercase()}" }.orElse(null),
        campos.valor().takeIf { it.positivo() }?.texto(),
        campos.quantidade().takeIf { it in 1..7 }?.let { "Restam $it" },
    )
}

fun ItemDoDia.rota() = "item/${id()}/${dia()}"
