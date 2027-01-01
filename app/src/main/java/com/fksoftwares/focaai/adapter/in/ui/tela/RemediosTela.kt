package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente

/** Aberta pelo Apoio: um toque em cada remédio que está faltando. */
@Composable
fun ComprarRemedioTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.apoio.carregarRemedios()
        onPauseOrDispose {}
    }
    val remedios = ambiente.apoio.remedios().observar() ?: return
    var outro by rememberSaveable { mutableStateOf("") }
    fun incluir() {
        if (outro.isNotBlank()) ambiente.apoio.marcarRemedio(outro.trim(), true)
        outro = ""
    }
    PaginaInterna(t(R.string.comprar_remedio), navegador::voltar) {
        Text(t(R.string.qual_esta_faltando), style = MaterialTheme.typography.headlineSmall)
        if (remedios.isNotEmpty())
            GrupoDeLinhas(remedios) { remedio ->
                fun marcar(falta: Boolean) = ambiente.apoio.marcarRemedio(remedio.nome(), falta)
                Linha(
                    remedio.nome(),
                    detalhe = if (remedio.falta()) t(R.string.falta_comprar) else null,
                    aoTocar = { marcar(!remedio.falta()) },
                    fim = {
                        if (remedio.falta())
                            IconButton({ ambiente.apoio.excluirRemedio(remedio.nome()) }) {
                                Icon(Icons.Rounded.Delete, t(R.string.excluir_x, remedio.nome()))
                            }
                        Switch(remedio.falta(), ::marcar)
                    },
                )
            }
        CampoDeTexto(
            outro,
            t(R.string.outro_remedio),
            aoTerminar = ::incluir,
            fim = { IconButton(::incluir) { Icon(Icons.Rounded.Add, t(R.string.adicionar)) } },
        ) {
            outro = it
        }
        Apoio(
            t(R.string.o_que_voce_marcar_aparece_em)
        )
    }
}

/** Em Hoje, quando o remédio que falta comprar não tem outro horário no dia. */
@Composable
fun FaixaDeCompra(nome: String, ambiente: Ambiente, modifier: Modifier = Modifier) =
    Destaque(modifier) {
        Text(t(R.string.comprar_remedio), style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(nome, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            BotaoDeCompra(nome, ambiente)
        }
    }

/** Sobre o amarelo, nos dois temas. */
@Composable
fun BotaoDeCompra(nome: String, ambiente: Ambiente, modifier: Modifier = Modifier) =
    Button(
        { ambiente.apoio.compreiRemedio(nome) },
        modifier.heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(cores.destaque.texto, cores.destaque.fundo),
    ) {
        Text(t(R.string.comprei_mais), style = MaterialTheme.typography.labelLarge)
    }
