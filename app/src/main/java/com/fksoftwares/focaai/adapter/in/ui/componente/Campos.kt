package com.fksoftwares.focaai.adapter.`in`.ui.componente

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@Composable
fun CampoDeTexto(
    valor: String,
    rotulo: String,
    modifier: Modifier = Modifier,
    linhas: Int = 1,
    ditado: Boolean = false,
    aoTerminar: (() -> Unit)? = null,
    fim: (@Composable () -> Unit)? = null,
    aoMudar: (String) -> Unit,
) {
    TextField(
        valor,
        aoMudar,
        modifier.fillMaxWidth(),
        label = { Text(rotulo) },
        singleLine = linhas == 1,
        minLines = linhas,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.medium,
        trailingIcon = fim ?: if (ditado) ({ Ditado(aoMudar) }) else null,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = if (linhas == 1) ImeAction.Done else ImeAction.Default,
            ),
        keyboardActions =
            if (aoTerminar == null) KeyboardActions.Default
            else KeyboardActions(onDone = { aoTerminar() }),
        colors =
            TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
    )
}

@Composable
private fun Ditado(aoOuvir: (String) -> Unit) {
    var disponivel by remember { mutableStateOf(true) }
    val ouvir =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            it.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.let(aoOuvir)
        }
    if (!disponivel) return
    IconButton({
        try {
            ouvir.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            )
        } catch (semDitado: ActivityNotFoundException) {
            disponivel = false
        }
    }) {
        Icon(Icons.Rounded.Mic, "Falar em vez de digitar")
    }
}

@Composable
fun lembrarLista(inicial: List<String>): SnapshotStateList<String> =
    rememberSaveable(
        saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })
    ) {
        inicial.toMutableStateList()
    }

@Composable
fun EditorDeEtapas(etapas: SnapshotStateList<String>, rotulo: String = "Adicionar etapa") {
    var nova by rememberSaveable { mutableStateOf("") }
    fun incluir() {
        if (nova.isNotBlank()) etapas.add(nova.trim())
        nova = ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (etapas.isNotEmpty())
            GrupoDeLinhas(etapas.toList().withIndex().toList()) { (indice, etapa) ->
                Linha(
                    etapa,
                    fim = {
                        IconButton({ if (indice < etapas.size) etapas.removeAt(indice) }) {
                            Icon(Icons.Rounded.Close, "Tirar $etapa")
                        }
                    },
                )
            }
        CampoDeTexto(
            nova,
            rotulo,
            aoTerminar = ::incluir,
            fim = {
                IconButton(::incluir) { Icon(Icons.Rounded.Add, "Incluir etapa") }
            },
        ) {
            nova = it
        }
    }
}
