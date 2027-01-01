package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.Sobreposicao
import java.time.LocalDate

/** O caminho para resolver, em Hoje e na Agenda. */
@Composable
fun LinhaDasSobreposicoes(
    pares: List<Sobreposicao>,
    rota: String,
    navegador: Navegador,
    modifier: Modifier = Modifier,
) {
    val primeiro = pares.firstOrNull { it.juntos() } ?: pares.first()
    val nomes = t(R.string.x_e_x, primeiro.primeiro().titulo(), primeiro.segundo().titulo())
    GrupoDeLinhas(listOf(primeiro), modifier) { par ->
        Linha(
            if (par.juntos()) t(R.string.itens_na_mesma_hora) else t(R.string.itens_muito_perto),
            detalhe =
                listOfNotNull(
                        nomes,
                        par.dia().curto().noMeioDaFrase(),
                        contar(R.plurals.e_mais_pares, pares.size - 1).takeIf { pares.size > 1 },
                    )
                    .joinToString(", "),
            aoTocar = { navegador.ir(rota) },
            inicio = { Selo(Icons.Rounded.Layers, cores.destaque) },
            fim = { Seta() },
        )
    }
}

/** @param dia nulo para os próximos dias */
@Composable
fun SobreposicoesTela(ambiente: Ambiente, navegador: Navegador, dia: LocalDate?) {
    LifecycleResumeEffect(ambiente, dia) {
        ambiente.sobreposicoes.carregar(dia)
        onPauseOrDispose {}
    }
    val pares = ambiente.sobreposicoes.lista().observar() ?: return
    PaginaInterna(t(R.string.conferir_os_horarios), navegador::voltar) {
        if (pares.isEmpty())
            Vazio(t(R.string.tudo_certo), t(R.string.nenhum_item_bate_com_outro_nesses))
        else Apoio(t(R.string.toque_em_um_item_para_mudar_2))
        pares.forEach { par ->
            Secao(par.dia().curto())
            Text(par.explicacao(), style = MaterialTheme.typography.titleSmall)
            GrupoDeLinhas(listOf(par.primeiro(), par.segundo())) { item ->
                Linha(
                    item.titulo(),
                    detalhe =
                        listOfNotNull(
                                horario(item),
                                item.sai().orElse(null)?.let { t(R.string.sair_as_x, it.hora()) },
                            )
                            .joinToString(", "),
                    aoTocar = { navegador.ir(item.rota()) },
                    inicio = { Selo(item.tipo().icone(), item.tipo().par()) },
                    fim = { Seta() },
                )
            }
            BotaoDeTexto(t(R.string.esta_certo_assim)) { ambiente.sobreposicoes.aceitar(par, dia) }
        }
    }
}

@Composable
private fun Sobreposicao.explicacao(): String {
    val quanto = duracao(minutos())
    val motivo =
        when {
            juntos() && minutos() == 0L -> t(R.string.um_acontece_durante_o_outro)
            juntos() -> t(R.string.x_ao_mesmo_tempo, quanto)
            minutos() == 0L -> t(R.string.um_comeca_na_hora_em_que)
            else -> t(R.string.so_x_entre_um_e_outro, quanto)
        }
    return if (porCausaDoTrajeto()) t(R.string.x_conta_o_tempo_de_se, motivo) else motivo
}
