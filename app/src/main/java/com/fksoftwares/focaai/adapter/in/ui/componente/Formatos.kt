package com.fksoftwares.focaai.adapter.`in`.ui.componente

import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Recorrencia
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val Portugues: Locale = Locale.forLanguageTag("pt-BR")

private val Hora = DateTimeFormatter.ofPattern("HH:mm", Portugues)
private val DiaCurto = DateTimeFormatter.ofPattern("EEE, d MMM", Portugues)
private val DiaLongo = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Portugues)
private val Mes = DateTimeFormatter.ofPattern("MMMM", Portugues)
private val MesEAno = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Portugues)

private fun String.maiuscula() = replaceFirstChar { it.titlecase(Portugues) }

fun LocalTime.texto(): String = format(Hora)

fun LocalDateTime.hora(): String = format(Hora)

fun LocalDate.curto(): String =
    when (this) {
        LocalDate.now() -> "Hoje"
        LocalDate.now().plusDays(1) -> "Amanhã"
        LocalDate.now().minusDays(1) -> "Ontem"
        else -> format(DiaCurto).replace(".", "").maiuscula()
    }

fun LocalDate.longo(): String = format(DiaLongo).maiuscula()

fun LocalDate.mes(): String =
    format(if (year == LocalDate.now().year) Mes else MesEAno).maiuscula()

fun Dinheiro.texto(): String =
    NumberFormat.getCurrencyInstance(Portugues)
        .apply { if (emCentavos() % 100 == 0L) maximumFractionDigits = 0 }
        .format(emCentavos() / 100.0)

/** 25 min, 1h, 1h35. */
fun duracao(minutos: Long): String =
    when {
        minutos < 60 -> "$minutos min"
        minutos % 60 == 0L -> "${minutos / 60}h"
        else -> "%dh%02d".format(minutos / 60, minutos % 60)
    }

fun contagem(segundos: Long): String {
    val positivo = maxOf(0, segundos)
    val horas = positivo / 3600
    val resto = "%02d:%02d".format(positivo % 3600 / 60, positivo % 60)
    return if (horas > 0) "$horas:$resto" else resto
}

val LetrasDaSemana = listOf("S", "T", "Q", "Q", "S", "S", "D")
val NomesDaSemana =
    listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")

fun Recorrencia.texto(): String =
    when {
        !repete() -> "Não repete"
        todoDia() -> "Todo dia"
        todoMes() -> "Todo mês"
        dias() == (1..5).map(DayOfWeek::of).toSet() -> "Dias úteis"
        else -> dias().sorted().joinToString(", ") { NomesDaSemana[it.value - 1].take(3) }
    }
