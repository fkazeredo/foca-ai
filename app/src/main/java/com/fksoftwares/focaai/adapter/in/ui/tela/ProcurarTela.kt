package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Achado

/** A lupa no alto da Agenda. */
@Composable
fun Lupa(navegador: Navegador) =
    IconButton({ navegador.ir("procurar") }, Modifier.alvo("procurar")) {
        Icon(Icons.Rounded.Search, t(R.string.procurar_na_agenda))
    }

/** Acha qualquer item por um pedaço do nome, sem saber o dia dele. */
@Composable
fun ProcurarTela(ambiente: Ambiente, navegador: Navegador) {
    var nome by rememberSaveable { mutableStateOf("") }
    LifecycleResumeEffect(nome) {
        ambiente.agenda.procurar(nome)
        onPauseOrDispose {}
    }
    DisposableEffect(ambiente) { onDispose { ambiente.agenda.procurar("") } }
    val achados = ambiente.agenda.achados().observar().orEmpty()
    PaginaInterna(t(R.string.procurar_na_agenda), navegador::voltar) {
        CampoDeTexto(nome, t(R.string.escreva_um_pedaco_do_nome), ditado = true) { nome = it }
        when {
            nome.isBlank() -> Apoio(t(R.string.aparece_tudo_o_que_voce_anotou))
            achados.isEmpty() -> Apoio(t(R.string.nenhum_item_com_esse_nome))
            else ->
                GrupoDeLinhas(achados) { achado ->
                    val item = achado.item()
                    Linha(
                        item.titulo(),
                        detalhe = quando(achado),
                        riscado = achado.encerrado(),
                        aoTocar = { navegador.ir(item.rota()) },
                        inicio = { Selo(item.tipo().icone(), item.tipo().par()) },
                        fim = { Seta() },
                    )
                }
        }
    }
}

/** "Trabalho, 9:00", "Todo dia, 8:00" ou "Seg., 4 de jan., 15:00". */
@Composable
private fun quando(achado: Achado): String {
    val quando = achado.item().plano().quando()
    val dia =
        achado.rotina().orElse(null)
            ?: if (quando.recorrencia().repete()) quando.recorrencia().texto()
            else quando.dia().orElse(null)?.curto() ?: t(R.string.sem_data)
    return listOfNotNull(dia, quando.hora().orElse(null)?.texto()).joinToString(", ")
}
