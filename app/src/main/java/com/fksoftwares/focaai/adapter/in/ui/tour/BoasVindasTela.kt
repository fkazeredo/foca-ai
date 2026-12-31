package com.fksoftwares.focaai.adapter.`in`.ui.tour

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*

/** A primeira abertura. A demonstração é um convite, não uma etapa. */
@Composable
fun BoasVindasTela(aoEscolher: (String) -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.safeDrawingPadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
        ) {
            Text(
                t(R.string.nome),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                t(R.string.voce_anota_o_que_quer_fazer),
                Modifier.padding(bottom = 16.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            BotaoPrincipal(t(R.string.comecar_a_usar), Modifier.fillMaxWidth()) {
                aoEscolher("hoje")
            }
            BotaoSuave(t(R.string.ver_a_demonstracao), Modifier.fillMaxWidth()) {
                aoEscolher("tour")
            }
            BotaoSuave(t(R.string.ler_o_manual), Modifier.fillMaxWidth()) { aoEscolher("manual") }
            Apoio(t(R.string.a_demonstracao_e_o_manual_ficam))
        }
    }
}
