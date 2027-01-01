package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.domain.item.Antecedencia
import com.fksoftwares.focaai.domain.item.Detalhes
import com.fksoftwares.focaai.domain.shared.Tempo
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

private val EM_MINUTOS = listOf(10, 30, 60, 120, Tempo.UM_DIA, 2 * Tempo.UM_DIA)
private val EM_DIAS = listOf(1, 2, 3, 7, 15, 30).map { it * Tempo.UM_DIA }

/** Dois números cabem em qualquer campo, e três nos dias. */
private const val MAIOR_NUMERO = 99
private const val MAIOR_NUMERO_DE_DIAS = 365

/** Dias, horas e minutos. Nenhum deles tem uma lista de valores permitidos. */
private enum class Unidade(val minutos: Int) {
    DIAS(Tempo.UM_DIA),
    HORAS(Tempo.UMA_HORA),
    MINUTOS(1),
}

/**
 * Uma quantidade de tempo, mostrada em palavras e escolhida campo a campo.
 *
 * @param opcoes atalhos, e não limites
 * @param maximo acima de um dia, o campo de dias aparece
 * @param obrigatoria dá para trocar, mas não para deixar sem
 * @param efeito o que a escolha provoca, para conferir antes de confirmar
 */
@Composable
fun EscolhaDeDuracao(
    rotulo: String,
    minutos: Int,
    opcoes: List<Int>,
    icone: ImageVector = Icons.Rounded.Timelapse,
    vazio: String = t(R.string.nao_sei),
    maximo: Int = Detalhes.MAIOR_DURACAO,
    obrigatoria: Boolean = false,
    efeito: @Composable (Int) -> String? = { null },
    aoEscolher: (Int) -> Unit,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    LinhaDeEscolha(
        icone,
        rotulo,
        if (minutos == 0) vazio else Tempo.emPalavras(minutos.toLong()).ler(),
        aoLimpar = if (minutos > 0 && !obrigatoria) ({ aoEscolher(0) }) else null,
    ) {
        aberto = true
    }
    if (aberto)
        DialogoDeTempo(rotulo, minutos, opcoes, maximo, efeito, { aberto = false }) {
            aoEscolher(it)
            aberto = false
        }
}

/** Um prazo em dias. */
@Composable
fun DialogoDeDias(
    titulo: String,
    atalhos: List<Int>,
    minimo: Int,
    maximo: Int,
    aoFechar: () -> Unit,
    aoEscolher: (Int) -> Unit,
) =
    DialogoDeTempo(
        titulo,
        0,
        atalhos.map { it * Tempo.UM_DIA },
        maximo * Tempo.UM_DIA,
        { null },
        aoFechar,
        minimo * Tempo.UM_DIA,
        listOf(Unidade.DIAS),
    ) {
        aoEscolher(it / Tempo.UM_DIA)
    }

@Composable
private fun DialogoDeTempo(
    titulo: String,
    inicial: Int,
    opcoes: List<Int>,
    maximo: Int,
    efeito: @Composable (Int) -> String?,
    aoFechar: () -> Unit,
    minimo: Int = 1,
    unidades: List<Unidade> =
        Unidade.entries.filter { it != Unidade.DIAS || maximo > Tempo.UM_DIA },
    aoEscolher: (Int) -> Unit,
) {
    var campos by rememberSaveable { mutableStateOf(ArrayList(emCampos(inicial, unidades))) }
    var escolhida by rememberSaveable { mutableStateOf(primeira(inicial, unidades)) }
    /** O número que já existia continua à vista; o primeiro digitado toma o lugar dele. */
    var intacto by rememberSaveable { mutableStateOf(true) }
    fun mudar(numero: Int) {
        campos = ArrayList(campos).also { it[unidades.indexOf(escolhida)] = numero }
        intacto = false
    }
    fun digitar(tecla: String) {
        val atual = if (intacto) 0 else campos[unidades.indexOf(escolhida)]
        val novo = (atual.toString() + tecla).toInt()
        val maior = if (escolhida == Unidade.DIAS) MAIOR_NUMERO_DE_DIAS else MAIOR_NUMERO
        if (novo <= maior) mudar(novo)
    }
    val total = unidades.withIndex().sumOf { (indice, unidade) -> campos[indice] * unidade.minutos }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    unidades.forEachIndexed { indice, unidade ->
                        Campo(unidade, campos[indice], unidade == escolhida, Modifier.weight(1f)) {
                            escolhida = unidade
                            intacto = true
                        }
                    }
                }
                Apoio(
                    when {
                        total > maximo -> t(
                            R.string.no_maximo_x,
                            Tempo.emPalavras(maximo.toLong()).ler(),
                        )
                        total == 0 -> t(R.string.toque_em_um_campo_e_escolha)
                        total < minimo -> t(
                            R.string.no_minimo_x,
                            Tempo.emPalavras(minimo.toLong()).ler(),
                        )
                        else -> efeito(total) ?: Tempo.emPalavras(total.toLong()).ler()
                    }
                )
                Atalhos(opcoes, total) {
                    campos = ArrayList(emCampos(it, unidades))
                    intacto = true
                }
                Teclado(::digitar) { mudar(campos[unidades.indexOf(escolhida)] / 10) }
            }
        },
        confirmButton = {
            TextButton({ aoEscolher(total) }, enabled = total in minimo..maximo) {
                Text(t(R.string.pronto))
            }
        },
        dismissButton = { TextButton(aoFechar) { Text(t(R.string.cancelar)) } },
    )
}

private fun emCampos(minutos: Int, unidades: List<Unidade>): List<Int> {
    var resto = minutos
    return unidades.map { unidade ->
        val quantos = resto / unidade.minutos
        resto -= quantos * unidade.minutos
        quantos
    }
}

/** Abre no campo que a pessoa usou da última vez. */
private fun primeira(minutos: Int, unidades: List<Unidade>): Unidade =
    unidades.zip(emCampos(minutos, unidades)).firstOrNull { it.second > 0 }?.first
        ?: unidades.last()

@Composable
private fun Campo(
    unidade: Unidade,
    valor: Int,
    escolhida: Boolean,
    modifier: Modifier,
    aoTocar: () -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    Surface(
        aoTocar,
        modifier.semantics { selected = escolhida },
        shape = MaterialTheme.shapes.medium,
        color = esquema.surfaceContainerHighest,
        border = if (escolhida) BorderStroke(2.dp, esquema.primary) else null,
    ) {
        Column(
            Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("$valor", style = MaterialTheme.typography.headlineMedium, maxLines = 1)
            Text(
                when (unidade) {
                    Unidade.DIAS -> t(R.string.campo_dias)
                    Unidade.HORAS -> t(R.string.campo_horas)
                    Unidade.MINUTOS -> t(R.string.campo_minutos)
                },
                style = MaterialTheme.typography.labelMedium,
                color = esquema.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Atalhos(opcoes: List<Int>, valor: Int, aoEscolher: (Int) -> Unit) {
    val esquema = MaterialTheme.colorScheme
    opcoes.chunked(3).forEach { fila ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fila.forEach { minutos ->
                val marcado = minutos == valor
                Surface(
                    { aoEscolher(minutos) },
                    Modifier.weight(1f).heightIn(min = 48.dp).semantics { selected = marcado },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (marcado) esquema.primary else esquema.surfaceContainerHighest,
                    contentColor = if (marcado) esquema.onPrimary else esquema.onSurface,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            Tempo.emPalavras(minutos.toLong()).ler(),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * Quanto antes avisar. Não há o que escolher para a hora: nela, os dois tocam.
 *
 * @param emDias para vencimentos e datas, em que o atalho útil é o de dias
 * @param efeito quando o aviso chega, se já dá para saber
 */
@Composable
fun EscolhaDeAntecedencia(
    antecedencia: Antecedencia,
    emDias: Boolean = false,
    efeito: @Composable (Int) -> String? = { null },
    aoEscolher: (Antecedencia) -> Unit,
) {
    val notificacao = antecedencia.notificacao()
    val alarme = antecedencia.alarme()
    val atalhos = if (emDias) EM_DIAS else EM_MINUTOS
    Text(t(R.string.avisos), style = MaterialTheme.typography.titleSmall)
    EscolhaDeDuracao(
        t(R.string.notificacao_antes),
        notificacao,
        atalhos,
        Icons.Rounded.Notifications,
        t(R.string.sem_aviso),
        Antecedencia.LIMITE,
        efeito = efeito,
    ) {
        aoEscolher(Antecedencia.de(it, alarme))
    }
    EscolhaDeDuracao(
        t(R.string.alarme_antes),
        alarme,
        atalhos,
        Icons.Rounded.Alarm,
        t(R.string.sem_aviso),
        Antecedencia.LIMITE,
        efeito = efeito,
    ) {
        aoEscolher(Antecedencia.de(notificacao, it))
    }
    Apoio(
        if (emDias) t(R.string.no_dia_a_notificacao_e_o) else t(R.string.na_hora_a_notificacao_e_o)
    )
}

/**
 * A hora de um aviso, com o dia quando não é o mesmo do item.
 *
 * @param comData falso no que se repete, em que só dá para dizer quantos dias antes
 */
@Composable
fun horaDoAviso(quando: LocalDateTime, dia: LocalDate, comData: Boolean): String {
    val dias = ChronoUnit.DAYS.between(quando.toLocalDate(), dia)
    return when {
        dias == 0L -> quando.hora()
        comData -> t(R.string.dia_e_hora, quando.toLocalDate().curto(), quando.hora())
        dias > 0 -> t(
            R.string.x_antes_as_x,
            Tempo.emPalavras(dias * Tempo.UM_DIA).ler(),
            quando.hora(),
        )
        else -> t(R.string.no_dia_seguinte_as_x, quando.hora())
    }
}
