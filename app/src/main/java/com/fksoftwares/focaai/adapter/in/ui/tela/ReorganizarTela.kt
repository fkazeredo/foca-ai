package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.ItemDoDia

/** O que é fixo fica; o resto a pessoa decide um por um. */
@Composable
fun ReorganizarTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        onPauseOrDispose {}
    }
    val plano = ambiente.hoje.replanejamento().observar()
    PaginaInterna("Recomeçar daqui", navegador::voltar) {
        if (plano == null) return@PaginaInterna
        Text(
            plano.livreAte().map { "Você tem até ${it.hora()} livre." }
                .orElse("O resto do dia está livre."),
            style = MaterialTheme.typography.headlineSmall,
        )
        if (plano.itens().isEmpty()) {
            Apoio("Nada para reorganizar. Seu dia está em ordem.")
            return@PaginaInterna
        }
        Apoio("O que se repete e o que ainda vai acontecer fica como está.")
        plano.itens().forEach { Sugestao(it, plano.cabeAgora(it), ambiente, navegador) }
    }
}

@Composable
private fun Sugestao(
    item: ItemDoDia,
    cabeAgora: Boolean,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    val hoje = item.dia()
    val era = item.item().plano().quando().dia().orElse(hoje)
    Cartao {
        Text(item.titulo(), style = MaterialTheme.typography.titleMedium)
        Apoio(
            (if (cabeAgora) "Cabe agora" else "Precisa de mais tempo livre") +
                if (era < hoje) ", era de ${era.curto().lowercase()}" else ""
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (era != hoje)
                BotaoSuave("Hoje", Modifier.weight(1f)) {
                    ambiente.hoje.mover(item.id(), hoje, era)
                }
            BotaoSuave("Amanhã", Modifier.weight(1f)) {
                ambiente.hoje.mover(item.id(), hoje.plusDays(1), era)
            }
        }
        BotaoDeTexto("Abrir", Modifier.fillMaxWidth()) { navegador.ir(item.rota()) }
    }
}
