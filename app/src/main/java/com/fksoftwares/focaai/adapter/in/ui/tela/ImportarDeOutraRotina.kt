package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.domain.item.Item
import com.fksoftwares.focaai.domain.rotina.Rotina

/** Traz cópias de itens que já existem em outras rotinas, para não montar tudo de novo. */
@Composable
fun ImportarDeOutraRotina(
    outras: Map<Rotina, List<Item>>,
    aoImportar: (List<Item>) -> Unit,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    BotaoSuave(t(R.string.importar_de_outra_rotina), Modifier.fillMaxWidth()) { aberto = true }
    if (aberto)
        Escolha(outras, { aberto = false }) {
            aberto = false
            aoImportar(it)
        }
}

@Composable
private fun Escolha(
    outras: Map<Rotina, List<Item>>,
    aoFechar: () -> Unit,
    aoImportar: (List<Item>) -> Unit,
) {
    var marcados by rememberSaveable { mutableStateOf(ArrayList<String>()) }
    fun marcar(itens: List<Item>, sim: Boolean) {
        val ids = itens.map { it.id().valor() }
        marcados = ArrayList(if (sim) (marcados + ids).distinct() else marcados - ids.toSet())
    }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = {
            Text(t(R.string.importar_de_outra_rotina), style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Apoio(t(R.string.os_itens_sao_copiados_mudar_aqui))
                outras.forEach { (rotina, itens) ->
                    val titulos = MaterialTheme.typography
                    Opcao(
                        rotina.nome().texto(),
                        itens.all { it.id().valor() in marcados },
                        titulos.titleSmall,
                    ) {
                        marcar(itens, it)
                    }
                    itens
                        .sortedBy {
                            val quando = it.plano().quando()
                            ordemNaRotina(quando.hora().orElse(null), quando.madrugada())
                        }
                        .forEach { item ->
                            val hora = item.plano().quando().hora().orElse(null)?.texto()
                            Opcao(
                                listOfNotNull(hora, item.titulo()).joinToString("  "),
                                item.id().valor() in marcados,
                                titulos.bodyLarge,
                            ) {
                                marcar(listOf(item), it)
                            }
                        }
                }
            }
        },
        confirmButton = {
            TextButton(
                { aoImportar(outras.values.flatten().filter { it.id().valor() in marcados }) },
                enabled = marcados.isNotEmpty(),
            ) {
                Text(t(R.string.importar))
            }
        },
        dismissButton = { TextButton(aoFechar) { Text(t(R.string.cancelar)) } },
    )
}

/** Tocar no nome da rotina marca ou desmarca todos os itens dela. */
@Composable
private fun Opcao(nome: String, marcado: Boolean, estilo: TextStyle, aoMudar: (Boolean) -> Unit) =
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(marcado, role = Role.Checkbox, onValueChange = aoMudar),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(marcado, null)
        Text(nome, style = estilo)
    }
