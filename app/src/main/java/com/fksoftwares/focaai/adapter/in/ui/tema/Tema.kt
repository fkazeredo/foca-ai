package com.fksoftwares.focaai.adapter.`in`.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.domain.preferencia.Preferencias

private val Tinta = Color(0xFF0E1833)
private val Azul = Color(0xFF1F4FD8)
private val Amarelo = Color(0xFFFFD42E)

private val Claras =
    lightColorScheme(
        primary = Azul,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD9E4FF),
        onPrimaryContainer = Tinta,
        secondary = Azul,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD9E4FF),
        onSecondaryContainer = Tinta,
        background = Color(0xFFEEF3FB),
        onBackground = Tinta,
        surface = Color(0xFFEEF3FB),
        onSurface = Tinta,
        onSurfaceVariant = Color(0xFF4A5672),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color.White,
        surfaceContainerHighest = Color(0xFFDCE4F3),
        outline = Color(0xFF6B7793),
        outlineVariant = Color(0xFFD3DBEA),
        error = Color(0xFFB3261E),
    )

private val Escuras =
    darkColorScheme(
        primary = Color(0xFFA9C2FF),
        onPrimary = Tinta,
        primaryContainer = Color(0xFF26345C),
        onPrimaryContainer = Color(0xFFE6EDFF),
        secondary = Color(0xFFA9C2FF),
        onSecondary = Tinta,
        secondaryContainer = Color(0xFF26345C),
        onSecondaryContainer = Color(0xFFE6EDFF),
        background = Tinta,
        onBackground = Color(0xFFF2F5FC),
        surface = Tinta,
        onSurface = Color(0xFFF2F5FC),
        onSurfaceVariant = Color(0xFFB9C6E8),
        surfaceContainerLowest = Color(0xFF1B2748),
        surfaceContainerLow = Color(0xFF1B2748),
        surfaceContainer = Color(0xFF15203E),
        surfaceContainerHigh = Color(0xFF1B2748),
        surfaceContainerHighest = Color(0xFF26345C),
        outline = Color(0xFF7C8DB8),
        outlineVariant = Color(0xFF33416C),
        error = Color(0xFFFFB4AB),
    )

@Immutable data class Par(val fundo: Color, val texto: Color)

/** Cores com significado próprio: cada tipo de item tem a sua, sempre junto de um ícone. */
@Immutable
data class CoresDoFoca(
    val tarefa: Par,
    val compromisso: Par,
    val rotina: Par,
    val alarme: Par,
    val compra: Par,
    val destaque: Par,
    val agora: Par,
    val agoraSuave: Color,
    val barraPassada: Color,
    val feito: Par,
)

private val ExtrasClaras =
    CoresDoFoca(
        tarefa = Par(Color(0xFFD9E4FF), Color(0xFF16398F)),
        compromisso = Par(Color(0xFFFBD0D2), Color(0xFF7A1820)),
        rotina = Par(Color(0xFFD3F1EE), Color(0xFF064D49)),
        alarme = Par(Color(0xFFFFF1B8), Color(0xFF4F3A00)),
        compra = Par(Color(0xFFEBE2FF), Color(0xFF4A2496)),
        destaque = Par(Amarelo, Tinta),
        agora = Par(Azul, Color.White),
        agoraSuave = Color(0xFFDCE6FF),
        barraPassada = Color(0xFF9DB8F5),
        feito = Par(Color(0xFF17803F), Color.White),
    )

private val ExtrasEscuras =
    CoresDoFoca(
        tarefa = Par(Color(0xFF26345C), Color(0xFFD9E4FF)),
        compromisso = Par(Color(0xFF55242C), Color(0xFFFFDADB)),
        rotina = Par(Color(0xFF0D4441), Color(0xFFC9F0EC)),
        alarme = Par(Color(0xFF4F3F0A), Color(0xFFFFF1B8)),
        compra = Par(Color(0xFF3D2D66), Color(0xFFEBE2FF)),
        destaque = Par(Amarelo, Tinta),
        agora = Par(Color(0xFF2A56D0), Color.White),
        agoraSuave = Color(0xFFDCE6FF),
        barraPassada = Color(0xFF4B62A3),
        feito = Par(Color(0xFF5BD88A), Tinta),
    )

private val LocalCores = staticCompositionLocalOf { ExtrasClaras }

val cores: CoresDoFoca
    @Composable get() = LocalCores.current

@OptIn(ExperimentalTextApi::class)
private val Figtree =
    FontFamily(
        listOf(400, 500, 600, 700, 800).map { peso ->
            Font(
                R.font.figtree,
                FontWeight(peso),
                variationSettings = FontVariation.Settings(FontVariation.weight(peso)),
            )
        }
    )

private fun estilo(tamanho: Int, linha: Int, peso: Int) =
    TextStyle(
        fontFamily = Figtree,
        fontSize = tamanho.sp,
        lineHeight = linha.sp,
        fontWeight = FontWeight(peso),
    )

private val Letras =
    Typography(
        displayLarge = estilo(68, 74, 800),
        displayMedium = estilo(46, 52, 800),
        displaySmall = estilo(36, 42, 800),
        headlineLarge = estilo(32, 38, 800),
        headlineMedium = estilo(28, 34, 800),
        headlineSmall = estilo(24, 30, 700),
        titleLarge = estilo(20, 26, 700),
        titleMedium = estilo(18, 24, 700),
        titleSmall = estilo(16, 22, 600),
        bodyLarge = estilo(17, 24, 400),
        bodyMedium = estilo(15, 21, 400),
        bodySmall = estilo(14, 19, 400),
        labelLarge = estilo(16, 22, 700),
        labelMedium = estilo(14, 18, 600),
        labelSmall = estilo(12, 16, 600),
    )

private val Formas =
    Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )

@Composable
fun TemaFoca(preferencias: Preferencias, conteudo: @Composable () -> Unit) {
    val escuro =
        when (preferencias.tema()) {
            Preferencias.Tema.CLARO -> false
            Preferencias.Tema.ESCURO -> true
            else -> isSystemInDarkTheme()
        }
    val doAparelho = preferencias.coresDoAparelho()
    val contexto = LocalContext.current
    val esquema =
        when {
            doAparelho && escuro -> dynamicDarkColorScheme(contexto)
            doAparelho -> dynamicLightColorScheme(contexto)
            escuro -> Escuras
            else -> Claras
        }
    CompositionLocalProvider(LocalCores provides if (escuro) ExtrasEscuras else ExtrasClaras) {
        MaterialTheme(
            colorScheme = esquema,
            typography = Letras,
            shapes = Formas,
            content = conteudo,
        )
    }
}
