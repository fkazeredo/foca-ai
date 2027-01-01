package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.DiaAberto
import com.fksoftwares.focaai.application.port.`in`.Hoje
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import java.time.LocalDate

/** Qualquer data: o que entra no dia, a que horas, e o que ficou de outros dias. */
@Composable
fun ReorganizarTela(ambiente: Ambiente, navegador: Navegador, inicio: LocalDate?) {
    var data by rememberSaveable { mutableStateOf(inicio ?: LocalDate.now()) }
    val dia = diaAberto(ambiente, data)
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        onPauseOrDispose {}
    }
    val hoje = ambiente.hoje.estado().observar() ?: return
    val aberto = dia.value
    if (aberto == null) PaginaInterna(t(R.string.reorganizar_o_dia), navegador::voltar) {}
    else
        key(aberto.data()) {
            Montagem(hoje, aberto, ambiente, navegador, { data = it }) {
                ambiente.dia.abrir(data) { dia.value = it }
            }
        }
}

@Composable
private fun Montagem(
    hoje: Hoje,
    dia: DiaAberto,
    ambiente: Ambiente,
    navegador: Navegador,
    aoMudarData: (LocalDate) -> Unit,
    aoMover: () -> Unit,
) {
    val edicao = rememberSaveable(saver = DiaEmEdicao.Guardador) { DiaEmEdicao.de(dia) }
    val envio = novoEnvio()
    PaginaInterna(
        t(R.string.reorganizar_o_dia),
        navegador::voltar,
        rodape = {
            BotaoPrincipal(t(R.string.salvar), Modifier.fillMaxWidth()) {
                ambiente.dia.salvar(
                    envio,
                    dia.data(),
                    edicao.escolhas(dia.feriado().orElse(null)),
                    navegador::voltar,
                )
            }
        },
    ) {
        EscolhaDeDia(dia.data(), t(R.string.dia)) { if (it != null) aoMudarData(it) }
        if (dia.data() == hoje.dia().data()) SoDeHoje(hoje, ambiente, navegador, aoMover)
        EscolhasDoDiaLista(dia, edicao, navegador)
        LinhaDoFeriado(dia.data(), dia.feriado().orElse(null), navegador)
    }
}

/** O tempo que sobra, o que ficou para trás e, à noite, o que já espera por amanhã. */
@Composable
private fun SoDeHoje(
    hoje: Hoje,
    ambiente: Ambiente,
    navegador: Navegador,
    aoMover: () -> Unit,
) {
    Apoio(
        hoje.livreAte().orElse(null)?.let { t(R.string.voce_tem_ate_x_livre, it.hora()) }
            ?: t(R.string.o_resto_do_dia_esta_livre)
    )
    if (anoiteceu(hoje, ambiente)) Amanha(hoje.amanha())
    if (hoje.deAntes().isEmpty()) return
    Secao(t(R.string.ficou_de_outros_dias))
    hoje.deAntes().forEach {
        DeOutroDia(ItemDoDia(it, hoje.dia().data()), ambiente, navegador, aoMover)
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
}

@Composable
private fun DeOutroDia(
    item: ItemDoDia,
    ambiente: Ambiente,
    navegador: Navegador,
    aoMover: () -> Unit,
) {
    val hoje = item.dia()
    val era = item.item().plano().quando().dia().orElse(hoje)
    Cartao {
        Text(item.titulo(), style = MaterialTheme.typography.titleMedium)
        Apoio(t(R.string.era_de_x, era.curto().lowercase()))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoSuave(t(R.string.hoje), Modifier.weight(1f)) {
                ambiente.hoje.mover(item.id(), hoje, era, aoMover)
            }
            BotaoSuave(t(R.string.amanha), Modifier.weight(1f)) {
                ambiente.hoje.mover(item.id(), hoje.plusDays(1), era, aoMover)
            }
        }
        BotaoDeTexto(t(R.string.abrir), Modifier.fillMaxWidth()) { navegador.ir(item.rota()) }
    }
}
