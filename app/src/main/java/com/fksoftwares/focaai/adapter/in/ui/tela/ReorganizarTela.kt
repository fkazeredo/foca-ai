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
import com.fksoftwares.focaai.domain.dia.Encaixe
import com.fksoftwares.focaai.domain.dia.SugestaoDeEncaixe
import java.time.LocalDate

/** Meu dia mudou: o que é fixo fica, o resto a pessoa decide um por um. */
@Composable
fun ReorganizarTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        onPauseOrDispose {}
    }
    val plano = ambiente.hoje.replanejamento().observar()
    PaginaInterna("Meu dia mudou", navegador::voltar) {
        if (plano == null) return@PaginaInterna
        val livres = plano.minutosLivres()
        Text(
            if (livres.isPresent) "Você tem ${duracao(livres.asLong)} até o próximo compromisso."
            else "Nenhum compromisso pela frente hoje.",
            style = MaterialTheme.typography.headlineSmall,
        )
        if (plano.sugestoes().isEmpty()) {
            Apoio("Nada para reorganizar. Seu dia está em ordem.")
            return@PaginaInterna
        }
        Apoio("Compromissos e tarefas com hora ficam como estão.")
        plano.sugestoes().forEach { Sugestao(it, ambiente, navegador) }
    }
}

@Composable
private fun Sugestao(sugestao: SugestaoDeEncaixe, ambiente: Ambiente, navegador: Navegador) {
    val tarefa = sugestao.tarefa()
    val hoje = LocalDate.now()
    val dia = tarefa.plano().dia().orElse(hoje)
    Cartao {
        Text(tarefa.titulo(), style = MaterialTheme.typography.titleMedium)
        Apoio(
            when (sugestao.encaixe()) {
                Encaixe.CABE_AGORA -> "Cabe agora"
                Encaixe.NAO_CABE_AGORA -> "Não cabe antes do próximo compromisso"
                else -> "Sem duração estimada"
            } + if (dia < hoje) ", era de ${dia.curto().lowercase()}" else ""
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (dia != hoje)
                BotaoSuave("Hoje", Modifier.weight(1f)) {
                    ambiente.hoje.mover(tarefa.id(), hoje, dia)
                }
            BotaoSuave("Amanhã", Modifier.weight(1f)) {
                ambiente.hoje.mover(tarefa.id(), hoje.plusDays(1), dia)
            }
        }
        BotaoDeTexto("Abrir tarefa", Modifier.fillMaxWidth()) {
            navegador.ir("tarefa/${tarefa.id()}")
        }
    }
}
