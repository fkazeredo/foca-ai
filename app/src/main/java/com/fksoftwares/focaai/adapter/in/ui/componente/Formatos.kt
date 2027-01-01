package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.shared.Textos
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Texto
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** O texto de um recurso, no idioma da pessoa. */
@Composable
fun t(@StringRes recurso: Int, vararg argumentos: Any): String =
    stringResource(recurso, *argumentos)

@Composable
fun contar(@PluralsRes recurso: Int, quantos: Int): String =
    pluralStringResource(recurso, quantos, quantos)

/** O que o núcleo disse, já no idioma da pessoa. */
@Composable fun Texto.ler(): String = Textos.ler(LocalContext.current, this)

/** O idioma dos textos, que pode ser diferente do idioma do aparelho. */
@Composable fun idioma(): Locale = Locale.forLanguageTag(t(R.string.idioma))

private val Hora = DateTimeFormatter.ofPattern("HH:mm")

/** Sempre em 24 horas, que não depende do idioma. */
fun LocalTime.texto(): String = format(Hora)

fun LocalDateTime.hora(): String = format(Hora)

@Composable
private fun LocalDate.no(formato: String): String {
    val idioma = idioma()
    return format(DateTimeFormatter.ofPattern(formato, idioma)).replaceFirstChar {
        it.titlecase(idioma)
    }
}

@Composable
fun LocalDate.curto(): String =
    when (this) {
        LocalDate.now() -> t(R.string.hoje)
        LocalDate.now().plusDays(1) -> t(R.string.amanha)
        LocalDate.now().minusDays(1) -> t(R.string.ontem)
        else -> no(t(R.string.formato_dia_curto)).replace(".", "")
    }

/** Hoje, Amanhã, Ontem ou o dia da semana inteiro. */
@Composable
fun LocalDate.titulo(): String =
    when (this) {
        LocalDate.now(),
        LocalDate.now().plusDays(1),
        LocalDate.now().minusDays(1) -> curto()
        else -> no(t(R.string.formato_dia_da_semana))
    }

/** O que completa o título: nos dias mais longe, o dia da semana já foi dito. */
@Composable
fun LocalDate.abaixoDoTitulo(): String =
    if (titulo() == curto()) longo() else no(t(R.string.formato_dia_e_mes))

@Composable fun LocalDate.longo(): String = no(t(R.string.formato_dia_longo))

@Composable
fun LocalDate.mes(): String =
    no(t(if (year == LocalDate.now().year) R.string.formato_mes else R.string.formato_mes_e_ano))

@Composable
fun Dinheiro.texto(): String = Textos.dinheiro(LocalContext.current, this)

/** 25 min, 1h, 1h35. */
@Composable
fun duracao(minutos: Long): String =
    when {
        minutos < 60 -> t(R.string.minutos, minutos)
        minutos % 60 == 0L -> t(R.string.duracao_em_horas, minutos / 60)
        else -> t(R.string.duracao_em_horas_e_minutos, minutos / 60, minutos % 60)
    }

/** Um texto que começa com maiúscula, depois de dois pontos. */
fun String.noMeioDaFrase(): String = replaceFirstChar { it.lowercase() }

fun contagem(segundos: Long): String {
    val positivo = maxOf(0, segundos)
    val horas = positivo / 3600
    val resto = "%02d:%02d".format(positivo % 3600 / 60, positivo % 60)
    return if (horas > 0) "$horas:$resto" else resto
}

@Composable
fun DayOfWeek.letra(): String = getDisplayName(TextStyle.NARROW, idioma()).uppercase(idioma())

@Composable fun DayOfWeek.nome(): String = getDisplayName(TextStyle.FULL, idioma())

@Composable
fun Recorrencia.texto(): String =
    when {
        !repete() -> t(R.string.nao_repete)
        todoDia() -> t(R.string.todo_dia)
        todoMes() -> t(R.string.todo_mes)
        todoAno() -> t(R.string.todo_ano)
        this == Recorrencia.diasUteis() -> t(R.string.segunda_a_sexta)
        else -> {
            val idioma = idioma()
            dias().sorted().joinToString(", ") {
                it.getDisplayName(TextStyle.SHORT, idioma).replace(".", "")
            }
        }
    }

/** Uma rotina sem dias só acontece quando a pessoa liga. */
@Composable
fun Recorrencia.daRotina(): String = if (repete()) texto() else t(R.string.sem_dias)
