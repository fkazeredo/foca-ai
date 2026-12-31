package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Apoio
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Selo
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo

/** O que dá para criar. Cada tipo leva ao próprio formulário. */
@Composable
fun OpcoesDeCriar(aoEscolher: (String) -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "O que você quer criar?",
            Modifier.padding(bottom = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        Opcao(
            Icons.Rounded.CheckCircle,
            cores.tarefa,
            "Tarefa",
            "Algo para fazer, com ou sem data",
            Modifier.alvo("criar-tarefa"),
        ) {
            aoEscolher("tarefa-form")
        }
        Opcao(
            Icons.Rounded.Event,
            cores.compromisso,
            "Compromisso",
            "Tem hora para começar e terminar",
        ) {
            aoEscolher("compromisso-form")
        }
        Opcao(Icons.Rounded.Repeat, cores.rotina, "Rotina", "Uma sequência que se repete") {
            aoEscolher("rotina-form")
        }
        Opcao(Icons.Rounded.Alarm, cores.alarme, "Alarme", "Toca na tela inteira") {
            aoEscolher("alarme-form")
        }
        Opcao(
            Icons.Rounded.ShoppingBag,
            cores.compra,
            "Compra",
            "Lista de mercado ou algo para pensar",
        ) {
            aoEscolher("compra-form")
        }
        Surface(
            { aoEscolher("rua") },
            Modifier.fillMaxWidth().padding(top = 6.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) {
            Row(
                Modifier.heightIn(min = 60.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, null)
                Text("Vou sair: ligar Modo Rua", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun Opcao(
    icone: ImageVector,
    par: Par,
    nome: String,
    descricao: String,
    modifier: Modifier = Modifier,
    aoTocar: () -> Unit,
) {
    Surface(
        aoTocar,
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            Modifier.heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Selo(icone, par)
            Column {
                Text(nome, style = MaterialTheme.typography.titleMedium)
                Apoio(descricao)
            }
        }
    }
}
