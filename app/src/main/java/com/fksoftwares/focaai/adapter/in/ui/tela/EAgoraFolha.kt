package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.GrupoDeLinhas
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Linha
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Selo
import com.fksoftwares.focaai.adapter.`in`.ui.componente.t
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores

private class Atalho(
    val icone: ImageVector,
    @StringRes val nome: Int,
    @StringRes val explicacao: Int,
    val rota: String,
)

private val Atalhos =
    listOf(
        Atalho(
            Icons.Rounded.PlayArrow,
            R.string.dar_o_primeiro_passo,
            R.string.uma_parte_pequena_por_5_minutos,
            "travado",
        ),
        Atalho(
            Icons.AutoMirrored.Rounded.Undo,
            R.string.voltar_ao_que_eu_fazia,
            R.string.para_quando_algo_tirou_voce_do,
            "retomar",
        ),
        Atalho(
            Icons.Rounded.Air,
            R.string.decidir_com_calma,
            R.string.um_minuto_antes_de_comprar_ou,
            "minuto",
        ),
        Atalho(
            Icons.Rounded.Refresh,
            R.string.reorganizar_o_dia,
            R.string.o_dia_mudou_o_plano_tambem,
            "reorganizar",
        ),
        Atalho(
            Icons.AutoMirrored.Rounded.DirectionsWalk,
            R.string.vou_sair,
            R.string.listas_orcamento_e_hora_de_voltar,
            "rua",
        ),
    )

/** A um toque de qualquer aba: cinco jeitos de seguir em frente. */
@Composable
fun OpcoesDeEAgora(aoEscolher: (String) -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            t(R.string.o_que_ajuda_neste_momento),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        GrupoDeLinhas(Atalhos) {
            Linha(
                t(it.nome),
                detalhe = t(it.explicacao),
                aoTocar = { aoEscolher(it.rota) },
                inicio = { Selo(it.icone, cores.tarefa) },
            )
        }
    }
}
