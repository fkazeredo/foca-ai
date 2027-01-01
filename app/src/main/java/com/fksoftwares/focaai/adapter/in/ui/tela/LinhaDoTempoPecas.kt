package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.domain.dia.ItemDoDia

private val Vao = 8.dp
private val Grossura = 6.dp

/** O espaço entre uma parte e outra do dia. A linha passa por ele. */
val EntrePartes = 12.dp

/** Cabe "00:00" com qualquer tamanho de letra. */
@Composable
private fun larguraDaHora(): Dp = with(LocalDensity.current) { 42.sp.toDp() }

/** Cheia no que já passou, suave no que vem. Segue a cor do tema, inclusive a do aparelho. */
@Composable
private fun corDaLinha(passou: Boolean): Color {
    val esquema = MaterialTheme.colorScheme
    return if (passou) esquema.primary
    else esquema.primary.copy(alpha = 0.4f).compositeOver(esquema.background)
}

/**
 * Um trecho da linha, atrás do conteúdo.
 *
 * @param primeiro começa no meio do círculo, e não no alto
 * @param ultimo termina no meio do círculo
 */
@Composable
private fun Modifier.trecho(passou: Boolean, primeiro: Boolean, ultimo: Boolean): Modifier {
    val cor = corDaLinha(passou)
    val centro = larguraDaHora() + Vao + TAMANHO_DO_CIRCULO / 2
    return drawBehind {
        val meio = (TAMANHO_DO_CIRCULO / 2).toPx()
        val alto = if (primeiro) meio else 0f
        val baixo = if (ultimo) meio else size.height
        if (baixo > alto)
            drawLine(
                cor,
                Offset(centro.toPx(), alto),
                Offset(centro.toPx(), baixo),
                Grossura.toPx(),
            )
    }
}

/** Uma coisa larga que corta a linha, como o cartão do que fazer agora. */
@Composable
fun SobreALinha(comecaAqui: Boolean, terminaAqui: Boolean, conteudo: @Composable () -> Unit) {
    val trecho =
        if (comecaAqui && terminaAqui) Modifier
        else Modifier.trecho(passou = false, primeiro = comecaAqui, ultimo = terminaAqui)
    Box(trecho.fillMaxWidth().padding(bottom = EntrePartes)) { conteudo() }
}

@Composable
fun TempoLivre(minutos: Long) =
    Apoio(
        t(R.string.livre_por_x, duracao(minutos)),
        Modifier.trecho(passou = false, primeiro = false, ultimo = false)
            .fillMaxWidth()
            .padding(
                start = larguraDaHora() + Vao + TAMANHO_DO_CIRCULO + Vao + 14.dp,
                bottom = EntrePartes,
            ),
    )

/** Onde um item está na linha. */
class NaLinha(val passou: Boolean, val primeiro: Boolean, val ultimo: Boolean)

/**
 * Um item do dia: a hora, o círculo sobre a linha e o nome.
 *
 * @param lugar nulo para o que não tem hora e fica fora da linha
 * @param faltaComprar deixa o item amarelo, com a resposta dentro dele
 */
@Composable
fun MomentoDoDia(
    item: ItemDoDia,
    detalhe: String,
    lugar: NaLinha?,
    aoMarcar: () -> Unit,
    aoAbrir: () -> Unit,
    modifier: Modifier = Modifier,
    faltaComprar: (@Composable () -> Unit)? = null,
) {
    val esquema = MaterialTheme.colorScheme
    val trecho =
        if (lugar == null) Modifier
        else Modifier.trecho(lugar.passou, lugar.primeiro, lugar.ultimo)
    Row(
        modifier.then(trecho).fillMaxWidth().padding(bottom = EntrePartes),
        horizontalArrangement = Arrangement.spacedBy(Vao),
    ) {
        Text(
            item.comeca().orElse(null)?.hora().orEmpty(),
            Modifier.width(larguraDaHora()).padding(top = 14.dp),
            style = MaterialTheme.typography.labelMedium,
            color = esquema.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
        )
        CirculoDeConcluir(
            !item.aberto(),
            item.titulo(),
            cor = item.tipo().par().texto,
            marcado =
                if (item.aberto() || item.feito()) cores.feito
                else Par(esquema.outline, esquema.background),
            fundo = esquema.background,
            aoTocar = aoMarcar,
        )
        Surface(
            aoAbrir,
            Modifier.weight(1f).heightIn(min = TAMANHO_DO_CIRCULO),
            shape = MaterialTheme.shapes.small,
            color =
                if (faltaComprar != null) cores.destaque.fundo else esquema.surfaceContainerLowest,
            contentColor =
                when {
                    faltaComprar != null -> cores.destaque.texto
                    item.aberto() -> esquema.onSurface
                    else -> esquema.onSurfaceVariant
                },
        ) {
            Column(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    item.titulo(),
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (item.aberto()) null else TextDecoration.LineThrough,
                )
                if (detalhe.isNotEmpty())
                    Text(
                        detalhe,
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            if (faltaComprar != null) LocalContentColor.current
                            else esquema.onSurfaceVariant,
                    )
                faltaComprar?.invoke()
            }
        }
    }
}
