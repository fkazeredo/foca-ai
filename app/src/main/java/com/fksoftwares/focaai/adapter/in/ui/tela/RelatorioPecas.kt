package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.domain.relatorio.Documento

private val ALTURA_DAS_BARRAS = 96.dp

/** O menor espaço em que cabem "100%" e o nome de um mês. */
private val LARGURA_DA_BARRA = 32.sp

fun Documento.Parte.temDados() = linhas().isNotEmpty() || barras().isNotEmpty()

/** Um assunto do relatório. A tela e a prévia do arquivo usam o mesmo desenho. */
@Composable
fun ParteDoRelatorio(parte: Documento.Parte) =
    Cartao {
        Secao(parte.titulo())
        if (parte.apoio().isNotEmpty()) Apoio(parte.apoio())
        if (parte.barras().isNotEmpty()) BarrasDoRelatorio(parte.barras())
        parte.linhas().forEach { LinhaDoRelatorio(it) }
    }

@Composable
private fun LinhaDoRelatorio(linha: Documento.Linha) {
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(linha.nome(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(linha.valor(), style = MaterialTheme.typography.titleSmall)
        }
        if (linha.porcento() != Documento.Linha.SEM_BARRA) Proporcao(linha.porcento())
        if (linha.detalhe().isNotEmpty()) Apoio(linha.detalhe())
    }
}

@Composable
private fun Proporcao(porcento: Int) =
    Box(
        Modifier.fillMaxWidth()
            .height(8.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Box(
            Modifier.fillMaxWidth(porcento / 100f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary)
        )
    }

/** O planejado atrás e o feito na frente. Com muitas barras e letra grande, o gráfico desliza. */
@Composable
private fun BarrasDoRelatorio(barras: List<Documento.Barra>) =
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val minima = with(LocalDensity.current) { LARGURA_DA_BARRA.toDp() }
        val largura = maxOf(maxWidth / barras.size, minima)
        val maior = barras.maxOf { it.contagem().planejados() }.coerceAtLeast(1)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.Bottom,
        ) {
            barras.forEach { ColunaDoRelatorio(it, maior, largura) }
        }
    }

@Composable
private fun ColunaDoRelatorio(barra: Documento.Barra, maior: Int, largura: Dp) {
    val contagem = barra.contagem()
    val descricao =
        if (contagem.semDados()) t(R.string.x_sem_dados, barra.rotulo())
        else t(R.string.x_x_de_x_feitos, barra.rotulo(), contagem.feitos(), contagem.planejados())
    Column(
        Modifier.width(largura).clearAndSetSemantics { contentDescription = descricao },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Rotulo(if (contagem.semDados()) "" else "${contagem.porcento()}%")
        Box(
            Modifier.fillMaxWidth(0.6f)
                .widthIn(max = 32.dp)
                .height(maxOf(4.dp, ALTURA_DAS_BARRAS * contagem.planejados() / maior))
                .clip(MaterialTheme.shapes.extraSmall)
                .background(
                    if (contagem.semDados()) MaterialTheme.colorScheme.surfaceContainerHighest
                    else cores.barraPassada
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                Modifier.fillMaxWidth()
                    .fillMaxHeight(contagem.porcento() / 100f)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Rotulo(barra.rotulo())
    }
}

@Composable
private fun Rotulo(texto: String) =
    Text(
        texto,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
    )
