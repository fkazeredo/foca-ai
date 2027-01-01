package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import java.util.UUID

/** Lê um LiveData. Cada publicação redesenha, mesmo que o objeto seja o mesmo. */
@Composable
fun <T> LiveData<T>.observar(): T? {
    val dono = LocalLifecycleOwner.current
    val estado = remember(this) { mutableStateOf(value, neverEqualPolicy()) }
    DisposableEffect(this, dono) {
        val ouvinte = Observer<T> { estado.value = it }
        observe(dono, ouvinte)
        onDispose { removeObserver(ouvinte) }
    }
    return estado.value
}

/** Identifica uma visita à tela, para dois toques em Salvar gravarem uma vez só. */
@Composable
fun novoEnvio(): String = rememberSaveable { UUID.randomUUID().toString() }

@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    cor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    corDoTexto: Color = MaterialTheme.colorScheme.onSurface,
    aoTocar: (() -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val corpo: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = conteudo,
        )
    }
    val forma = MaterialTheme.shapes.large
    if (aoTocar == null)
        Surface(modifier.fillMaxWidth(), shape = forma, color = cor, contentColor = corDoTexto) {
            corpo()
        }
    else
        Surface(
            aoTocar,
            modifier.fillMaxWidth(),
            shape = forma,
            color = cor,
            contentColor = corDoTexto,
        ) {
            corpo()
        }
}

/** Linhas separadas por fios dentro de um cartão só. */
@Composable
fun <T> GrupoDeLinhas(
    itens: List<T>,
    modifier: Modifier = Modifier,
    linha: @Composable (T) -> Unit,
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column {
            itens.forEachIndexed { indice, item ->
                if (indice > 0)
                    HorizontalDivider(
                        Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                linha(item)
            }
        }
    }
}

@Composable
fun Linha(
    titulo: String,
    modifier: Modifier = Modifier,
    detalhe: String? = null,
    riscado: Boolean = false,
    aoTocar: (() -> Unit)? = null,
    inicio: (@Composable () -> Unit)? = null,
    fim: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (aoTocar == null) Modifier else Modifier.clickable(onClick = aoTocar))
            .heightIn(min = 60.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        inicio?.invoke()
        Column(Modifier.weight(1f)) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (riscado) TextDecoration.LineThrough else null,
                color =
                    if (riscado) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
            )
            if (!detalhe.isNullOrBlank())
                Text(
                    detalhe,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }
        fim?.invoke(this)
    }
}

@Composable
fun Seta() =
    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun Selo(icone: ImageVector, par: Par, modifier: Modifier = Modifier) {
    Surface(modifier.size(44.dp), shape = MaterialTheme.shapes.small, color = par.fundo) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icone, null, Modifier.size(24.dp), tint = par.texto)
        }
    }
}

/**
 * O círculo de concluir, com uma borda fina em volta. Feito, fica verde por inteiro.
 *
 * @param cor a de antes de marcar
 * @param marcado a de depois
 * @param fundo esconde o que passa por trás
 */
@Composable
fun CirculoDeConcluir(
    feito: Boolean,
    nome: String,
    cor: Color = MaterialTheme.colorScheme.primary,
    marcado: Par = cores.feito,
    fundo: Color = Color.Transparent,
    aoTocar: () -> Unit,
) {
    val descricao = if (feito) t(R.string.reabrir_x, nome) else t(R.string.concluir_x, nome)
    val contorno = if (feito) marcado.fundo else cor
    Box(
        Modifier.size(TAMANHO_DO_CIRCULO)
            .clip(CircleShape)
            .clickable(role = Role.Checkbox, onClick = aoTocar)
            .semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(38.dp)
                .background(fundo, CircleShape)
                .border(1.dp, contorno.copy(alpha = 0.55f), CircleShape)
                .padding(4.dp)
                .background(if (feito) marcado.fundo else Color.Transparent, CircleShape)
                .border(3.dp, contorno, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (feito) Icon(Icons.Rounded.Check, null, Modifier.size(22.dp), marcado.texto)
        }
    }
}

/** Toda a área de toque. O desenho é um pouco menor. */
val TAMANHO_DO_CIRCULO = 48.dp

/**
 * Uma linha que pede atenção.
 *
 * @param respostas ficam embaixo, lado a lado; sem nenhuma, a linha toda leva a outra tela
 */
@Composable
fun LinhaDeAviso(
    icone: ImageVector,
    par: Par,
    titulo: String,
    detalhe: String,
    aoTocar: () -> Unit,
    respostas: List<Pair<String, () -> Unit>> = emptyList(),
) =
    Column {
        Linha(
            titulo,
            detalhe = detalhe,
            aoTocar = aoTocar,
            inicio = { Selo(icone, par) },
            fim = { Seta() },
        )
        if (respostas.isNotEmpty())
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                respostas.forEach { (nome, responder) ->
                    BotaoSuave(nome, Modifier.weight(1f), aoTocar = responder)
                }
            }
    }

@Composable
fun Secao(texto: String, modifier: Modifier = Modifier) =
    Text(
        texto,
        modifier.padding(top = 6.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )

@Composable
fun Apoio(texto: String, modifier: Modifier = Modifier) =
    Text(
        texto,
        modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

@Composable
fun BotaoPrincipal(
    texto: String,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    ativo: Boolean = true,
    aoTocar: () -> Unit,
) {
    Button(
        aoTocar,
        modifier.heightIn(min = 56.dp),
        enabled = ativo,
        shape = MaterialTheme.shapes.small,
    ) {
        if (icone != null) Icon(icone, null, Modifier.padding(end = 8.dp).size(22.dp))
        Text(texto)
    }
}

@Composable
fun BotaoSuave(
    texto: String,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    ativo: Boolean = true,
    aoTocar: () -> Unit,
) {
    FilledTonalButton(
        aoTocar,
        modifier.heightIn(min = 52.dp),
        enabled = ativo,
        shape = MaterialTheme.shapes.small,
    ) {
        if (icone != null) Icon(icone, null, Modifier.padding(end = 8.dp).size(20.dp))
        Text(texto)
    }
}

@Composable
fun BotaoDeTexto(
    texto: String,
    modifier: Modifier = Modifier,
    perigo: Boolean = false,
    aoTocar: () -> Unit,
) {
    TextButton(
        aoTocar,
        modifier.heightIn(min = 48.dp),
        colors =
            if (perigo)
                ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            else ButtonDefaults.textButtonColors(),
    ) {
        Text(texto)
    }
}

@Composable
fun <T> Segmentos(
    opcoes: List<Pair<T, String>>,
    escolhida: T?,
    modifier: Modifier = Modifier,
    aoEscolher: (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        opcoes.forEachIndexed { indice, (valor, nome) ->
            SegmentedButton(
                selected = valor == escolhida,
                onClick = { aoEscolher(valor) },
                shape =
                    SegmentedButtonDefaults.itemShape(
                        indice,
                        opcoes.size,
                        RoundedCornerShape(16.dp),
                    ),
                icon = {},
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(nome, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

/** Divide uma tela em partes. Cada aba tem a largura do próprio nome, e a barra desliza. */
@Composable
fun <T> AbasDeslizantes(
    abas: List<Pair<T, String>>,
    escolhida: T,
    modifier: Modifier = Modifier,
    aoEscolher: (T) -> Unit,
) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()) {
        abas.forEach { (valor, nome) -> Aba(nome, valor == escolhida) { aoEscolher(valor) } }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Aba(nome: String, marcada: Boolean, aoTocar: () -> Unit) {
    val principal = MaterialTheme.colorScheme.primary
    val vista = remember { BringIntoViewRequester() }
    LaunchedEffect(marcada) { if (marcada) vista.bringIntoView() }
    Box(
        Modifier.bringIntoViewRequester(vista)
            .selectable(marcada, role = Role.Tab, onClick = aoTocar)
            .drawBehind {
                val traco = 3.dp.toPx()
                val baixo = Offset(0f, size.height - traco)
                if (marcada) drawRect(principal, baixo, Size(size.width, traco))
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            nome,
            style = MaterialTheme.typography.titleSmall,
            color = if (marcada) principal else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Uma alternativa, com a explicação que ajuda a escolher. */
class Opcao<T>(val valor: T, val nome: String, val explicacao: String? = null)

/** Todas as alternativas à vista, uma por linha. */
@Composable
fun <T> ListaDeOpcoes(opcoes: List<Opcao<T>>, escolhida: T?, aoEscolher: (T) -> Unit) =
    GrupoDeLinhas(opcoes) { opcao ->
        Linha(
            opcao.nome,
            detalhe = opcao.explicacao,
            aoTocar = { aoEscolher(opcao.valor) },
            fim = { RadioButton(opcao.valor == escolhida, null) },
        )
    }

@Composable
fun Interruptor(
    titulo: String,
    detalhe: String?,
    ligado: Boolean,
    aoMudar: (Boolean) -> Unit,
) {
    Linha(
        titulo,
        detalhe = detalhe,
        aoTocar = { aoMudar(!ligado) },
        fim = { Switch(ligado, aoMudar) },
    )
}

@Composable
fun Vazio(titulo: String, texto: String, acao: String? = null, aoTocar: () -> Unit = {}) {
    Cartao {
        Text(titulo, style = MaterialTheme.typography.titleLarge)
        Apoio(texto)
        if (acao != null) BotaoPrincipal(acao, aoTocar = aoTocar)
    }
}

@Composable
fun Destaque(modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) =
    Cartao(
        modifier,
        cor = cores.destaque.fundo,
        corDoTexto = cores.destaque.texto,
        conteudo = conteudo,
    )
