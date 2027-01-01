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
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Hoje
import com.fksoftwares.focaai.domain.dia.ItemDoDia

/** O que é fixo fica; o resto a pessoa decide um por um. */
@Composable
fun ReorganizarTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        onPauseOrDispose {}
    }
    val plano = ambiente.hoje.replanejamento().observar()
    val hoje = ambiente.hoje.estado().observar()
    PaginaInterna(t(R.string.reorganizar_o_dia), navegador::voltar) {
        if (plano == null) return@PaginaInterna
        Text(
            plano.livreAte().orElse(null)?.let { t(R.string.voce_tem_ate_x_livre, it.hora()) }
                ?: t(R.string.o_resto_do_dia_esta_livre),
            style = MaterialTheme.typography.headlineSmall,
        )
        if (hoje != null) LinhaDoFeriado(hoje.dia(), navegador)
        if (hoje != null && anoiteceu(hoje, ambiente)) Amanha(hoje.amanha())
        if (plano.itens().isEmpty()) {
            Apoio(t(R.string.nada_para_reorganizar_seu_dia_esta))
            return@PaginaInterna
        }
        Apoio(t(R.string.o_que_se_repete_e_o))
        plano.itens().forEach { Sugestao(it, plano.cabeAgora(it), ambiente, navegador) }
    }
}

private fun anoiteceu(hoje: Hoje, ambiente: Ambiente): Boolean =
    !hoje.agora().isBefore(
        hoje.dia().data().atTime(ambiente.ajustes.atuais().ritmo().noite())
    )

/** À noite, o que importa é ver se o dia seguinte cabe. */
@Composable
private fun Amanha(itens: List<ItemDoDia>) {
    Secao(t(R.string.amanha_ja_tem))
    if (itens.isEmpty()) Apoio(t(R.string.nada_com_hora_marcada))
    else
        GrupoDeLinhas(itens) { item ->
            Linha(
                item.titulo(),
                fim = {
                    item.comeca().orElse(null)?.let {
                        Text(it.hora(), style = MaterialTheme.typography.labelLarge)
                    }
                },
            )
        }
    Secao(t(R.string.ainda_de_hoje))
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
            listOfNotNull(
                    if (cabeAgora) t(R.string.cabe_agora)
                    else t(R.string.precisa_de_mais_tempo_livre),
                    if (era < hoje) t(R.string.era_de_x, era.curto().lowercase()) else null,
                )
                .joinToString(", ")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (era != hoje)
                BotaoSuave(t(R.string.hoje), Modifier.weight(1f)) {
                    ambiente.hoje.mover(item.id(), hoje, era)
                }
            BotaoSuave(t(R.string.amanha), Modifier.weight(1f)) {
                ambiente.hoje.mover(item.id(), hoje.plusDays(1), era)
            }
        }
        BotaoDeTexto(t(R.string.abrir), Modifier.fillMaxWidth()) { navegador.ir(item.rota()) }
    }
}
