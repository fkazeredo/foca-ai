package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Tudo
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.rotina.Rotina
import com.fksoftwares.focaai.domain.shared.Madrugada
import java.time.LocalTime
import java.util.Optional

/** Conjuntos que se repetem. Vários podem valer no mesmo dia. */
@Composable
fun RotinasTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.tudo.carregar()
        onPauseOrDispose {}
    }
    val tudo = ambiente.tudo.estado().observar() ?: return
    PaginaDeAba(t(R.string.rotinas), navegador) {
        if (tudo.rotinas.isEmpty())
            item(key = "sem-rotinas") {
                Vazio(
                    t(R.string.monte_o_que_se_repete),
                    t(R.string.trabalho_cuidados_fim_de_semana_cada),
                    t(R.string.criar_rotina),
                ) {
                    navegador.ir("rotina-form")
                }
            }
        tudo.rotinas.forEachIndexed { indice, rotina ->
            umaRotina(rotina, tudo, indice == 0, ambiente, navegador)
        }
        if (tudo.rotinas.isNotEmpty())
            item(key = "nova") {
                BotaoSuave(t(R.string.nova_rotina), Modifier.fillMaxWidth()) {
                    navegador.ir("rotina-form")
                }
            }
    }
}

private fun LazyListScope.umaRotina(
    rotina: Rotina,
    tudo: Tudo,
    primeira: Boolean,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    val itens =
        tudo.itens
            .filter { it.plano().rotina() == Optional.of(rotina.id()) }
            .sortedBy { ordemNaRotina(it.tipo(), it.plano().quando().hora().orElse(null)) }
    item(key = "rotina-${rotina.id()}") {
        Column(if (primeira) Modifier.alvo("rotina") else Modifier) {
            Cabecalho(rotina, tudo, ambiente, navegador)
            if (itens.isNotEmpty())
                GrupoDeLinhas(itens) { item ->
                    Linha(
                        item.titulo(),
                        detalhe = detalheNaRotina(
                            item.tipo(),
                            item.plano().quando().hora().orElse(null),
                            item.plano().detalhes().minutos(),
                        ),
                        aoTocar = { navegador.ir("item/${item.id()}/${tudo.hoje}") },
                        inicio = { Selo(item.tipo().icone(), item.tipo().par()) },
                        fim = {
                            Text(
                                item.plano().quando().hora().orElse(null)?.texto()
                                    ?: t(R.string.sem_hora),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            if (itens.isEmpty()) Apoio(t(R.string.ainda_nao_tem_nada_nesta_rotina))
            FlowRow {
                BotaoDeTexto(t(R.string.editar_rotina)) {
                    navegador.ir("rotina-form/${rotina.id()}")
                }
                BotaoDeTexto(t(R.string.duplicar_rotina)) {
                    navegador.ir("rotina-form/${rotina.id()}/$DUPLICAR")
                }
            }
        }
    }
}

/** O tipo, quanto dura e se já é depois da meia-noite: sem isso, 1:00 depois de 23:00 confunde. */
@Composable
fun detalheNaRotina(tipo: TipoDeItem, hora: LocalTime?, minutos: Int): String =
    listOfNotNull(
            tipo.nome(),
            if (minutos > 0) duracao(minutos.toLong()) else null,
            if (fechaODia(tipo, hora)) t(R.string.x_na_madrugada_seguinte) else null,
        )
        .joinToString(", ")

private fun fechaODia(tipo: TipoDeItem, hora: LocalTime?) =
    hora != null && tipo != TipoDeItem.ACORDAR && Madrugada.contem(hora)

/** Na ordem em que o dia acontece: dormir à 1:00 é a última coisa, e não a primeira. */
fun ordemNaRotina(tipo: TipoDeItem, hora: LocalTime?): Int =
    when {
        hora == null -> Int.MAX_VALUE
        fechaODia(tipo, hora) -> hora.toSecondOfDay() + 24 * 3600
        else -> hora.toSecondOfDay()
    }

@Composable
private fun Cabecalho(
    rotina: Rotina,
    tudo: Tudo,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    val vale = rotina.vale(tudo.hoje)
    val descricao = t(R.string.rotina_vale_hoje, rotina.nome().texto())
    Linha(
        rotina.nome().texto(),
        detalhe =
            if (vale) t(R.string.dias_vale_hoje, rotina.dias().daRotina())
            else t(R.string.dias_nao_vale_hoje, rotina.dias().daRotina()),
        inicio = { Selo(Icons.Rounded.Repeat, cores.destaque) },
        fim = {
            Switch(
                vale,
                { ambiente.tudo.ligarRotina(rotina.id(), tudo.hoje, it) },
                Modifier.semantics { contentDescription = descricao },
            )
        },
    )
}
