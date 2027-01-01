package com.fksoftwares.focaai.adapter.`in`.ui.componente

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.fksoftwares.focaai.R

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
        colors = coresDoCampo(),
    )
}

/** Um número com o teclado de números. Guarda o texto, para a vírgula não sumir no meio. */
@Composable
fun CampoDeNumero(
    valor: String,
    rotulo: String,
    decimal: Boolean = false,
    aoMudar: (String) -> Unit,
) =
    TextField(
        valor,
        { novo ->
            if (novo.length <= 6 && novo.all { it.isDigit() || (decimal && it in ",.") })
                aoMudar(novo)
        },
        Modifier.fillMaxWidth(),
        label = { Text(rotulo) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
    )

/** Uma senha escondida, com o olho para conferir o que foi digitado. */
@Composable
fun CampoDeSenha(
    valor: String,
    rotulo: String,
    modifier: Modifier = Modifier,
    aoMudar: (String) -> Unit,
) {
    var visivel by remember { mutableStateOf(false) }
    TextField(
        valor,
        aoMudar,
        modifier.fillMaxWidth(),
        label = { Text(rotulo) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.medium,
        trailingIcon = {
            IconButton({ visivel = !visivel }) {
                Icon(
                    if (visivel) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    if (visivel) t(R.string.esconder_a_senha) else t(R.string.mostrar_a_senha),
                )
            }
        },
        visualTransformation =
            if (visivel) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        colors = coresDoCampo(),
    )
}

@Composable
private fun coresDoCampo() =
    TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
    )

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
    val idioma = t(R.string.idioma)
    IconButton({
        try {
            ouvir.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            )
        } catch (semDitado: ActivityNotFoundException) {
            disponivel = false
        }
    }) {
        Icon(Icons.Rounded.Mic, t(R.string.falar_em_vez_de_digitar))
    }
}
