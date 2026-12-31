package com.fksoftwares.focaai.adapter.`in`.ui.tela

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
import com.fksoftwares.focaai.adapter.`in`.ui.componente.GrupoDeLinhas
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Linha
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Selo
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores

private class Atalho(
    val icone: ImageVector,
    val nome: String,
    val explicacao: String,
    val rota: String,
)

private val Atalhos =
    listOf(
        Atalho(Icons.Rounded.PlayArrow, "Dar o primeiro passo", "Uma parte pequena, por 5 minutos", "travado"),
        Atalho(Icons.AutoMirrored.Rounded.Undo, "Retomar o fio", "Voltar para onde eu estava", "retomar"),
        Atalho(Icons.Rounded.Air, "Decidir com calma", "Um minuto antes de comprar ou responder", "minuto"),
        Atalho(Icons.Rounded.Refresh, "Recomeçar daqui", "O dia mudou, o plano também muda", "reorganizar"),
        Atalho(Icons.AutoMirrored.Rounded.DirectionsWalk, "Vou sair", "Listas, orçamento e hora de voltar", "rua"),
    )

/** A um toque de qualquer aba: cinco jeitos de seguir em frente. */
@Composable
fun OpcoesDeDestravar(aoEscolher: (String) -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Como você quer seguir?",
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        GrupoDeLinhas(Atalhos) {
            Linha(
                it.nome,
                detalhe = it.explicacao,
                aoTocar = { aoEscolher(it.rota) },
                inicio = { Selo(it.icone, cores.tarefa) },
            )
        }
    }
}
