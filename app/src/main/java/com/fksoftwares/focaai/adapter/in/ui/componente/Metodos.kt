package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco

@Composable
fun MetodoDeFoco.nome(): String =
    when {
        this == MetodoDeFoco.INICIO_CURTO -> t(R.string.inicio_curto)
        this == MetodoDeFoco.POMODORO -> t(R.string.pomodoro)
        this == MetodoDeFoco.FLOWTIME -> t(R.string.flowtime)
        this == MetodoDeFoco.LIVRE -> t(R.string.livre)
        else -> t(R.string.do_meu_jeito)
    }

@Composable
fun MetodoDeFoco.descricao(): String =
    when {
        this == MetodoDeFoco.INICIO_CURTO -> t(R.string.inicio_curto_explicado)
        this == MetodoDeFoco.POMODORO -> t(R.string.pomodoro_explicado)
        this == MetodoDeFoco.FLOWTIME -> t(R.string.flowtime_explicado)
        this == MetodoDeFoco.LIVRE -> t(R.string.livre_explicado)
        else -> t(R.string.meu_metodo_explicado, minutos(), pausa(), blocos())
    }

/** As técnicas de trabalhar e pausar, cada uma com o que ela faz. */
@Composable
fun ListaDeMetodos(atual: MetodoDeFoco, aoEscolher: (MetodoDeFoco) -> Unit) {
    var montando by remember { mutableStateOf(false) }
    val meu = if (atual.meu()) atual else MetodoDeFoco.personalizado(30, 5, 3)
    GrupoDeLinhas(MetodoDeFoco.PRONTOS + meu) { metodo ->
        Linha(
            metodo.nome(),
            detalhe =
                if (metodo.meu() && !atual.meu()) t(R.string.meu_metodo_convite)
                else metodo.descricao(),
            aoTocar = { if (metodo.meu()) montando = true else aoEscolher(metodo) },
            fim = { RadioButton(metodo == atual, null) },
        )
    }
    if (montando)
        DialogoDoMeuMetodo(meu, { montando = false }) {
            montando = false
            aoEscolher(it)
        }
}

/** Para formulários: uma linha que abre a lista. Nulo segue o padrão dos Ajustes. */
@Composable
fun EscolhaDeMetodo(
    escolhido: MetodoDeFoco?,
    padrao: MetodoDeFoco,
    rotulo: String = t(R.string.como_dividir_o_tempo),
    aoEscolher: (MetodoDeFoco?) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaDeEscolha(
        Icons.Rounded.Timer,
        rotulo,
        (escolhido ?: padrao).nome(),
        aoLimpar = if (escolhido != null) ({ aoEscolher(null) }) else null,
    ) {
        aberto = true
    }
    if (aberto)
        AlertDialog(
            onDismissRequest = { aberto = false },
            title = { Text(rotulo, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ListaDeMetodos(escolhido ?: padrao) {
                        aberto = false
                        aoEscolher(it)
                    }
                }
            },
            confirmButton = { BotaoDeTexto(t(R.string.cancelar)) { aberto = false } },
        )
}

@Composable
private fun DialogoDoMeuMetodo(
    inicial: MetodoDeFoco,
    aoFechar: () -> Unit,
    aoEscolher: (MetodoDeFoco) -> Unit,
) {
    var foco by remember { mutableIntStateOf(inicial.minutos()) }
    var pausa by remember { mutableIntStateOf(inicial.pausa()) }
    var blocos by remember { mutableIntStateOf(inicial.blocos()) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(t(R.string.do_meu_jeito), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Contador(
                    t(R.string.foco),
                    t(R.string.minutos, foco),
                    { foco = maxOf(5, foco - 5) },
                ) {
                    foco = minOf(240, foco + 5)
                }
                Contador(
                    t(R.string.pausa),
                    t(R.string.minutos, pausa),
                    { pausa = maxOf(1, pausa - 1) },
                ) {
                    pausa = minOf(60, pausa + 1)
                }
                Contador(t(R.string.blocos), "$blocos", { blocos = maxOf(1, blocos - 1) }) {
                    blocos = minOf(12, blocos + 1)
                }
            }
        },
        confirmButton = {
            BotaoDeTexto(t(R.string.usar)) {
                aoEscolher(MetodoDeFoco.personalizado(foco, pausa, blocos))
            }
        },
        dismissButton = { BotaoDeTexto(t(R.string.cancelar), aoTocar = aoFechar) },
    )
}

@Composable
private fun Contador(rotulo: String, valor: String, aoTirar: () -> Unit, aoPor: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        FilledTonalIconButton(aoTirar) { Icon(Icons.Rounded.Remove, t(R.string.menos_x, rotulo)) }
        Text(
            valor,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(aoPor) { Icon(Icons.Rounded.Add, t(R.string.mais_x, rotulo)) }
    }
}
