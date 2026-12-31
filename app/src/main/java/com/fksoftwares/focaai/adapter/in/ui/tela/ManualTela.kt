package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.manual.Bloco
import com.fksoftwares.focaai.adapter.`in`.ui.manual.Manual

/** O manual inteiro, sem internet. Sem capítulo escolhido, mostra o índice. */
@Composable
fun ManualTela(navegador: Navegador, capitulo: Int?) {
    val contexto = LocalContext.current
    val arquivo = t(R.string.arquivo_do_manual)
    val manual =
        remember(arquivo) {
            Manual.ler(contexto.assets.open(arquivo).bufferedReader().use { it.readText() })
        }
    if (capitulo == null) Indice(manual, navegador) else Leitura(manual, capitulo, navegador)
}

@Composable
private fun Indice(manual: Manual, navegador: Navegador) {
    PaginaInterna(t(R.string.manual), navegador::voltar) {
        manual.abertura().forEach { Desenho(it) }
        GrupoDeLinhas(manual.capitulos().withIndex().toList()) { (indice, capitulo) ->
            Linha(
                capitulo.titulo(),
                aoTocar = { navegador.ir("manual/$indice") },
                fim = { Seta() },
            )
        }
    }
}

@Composable
private fun Leitura(manual: Manual, indice: Int, navegador: Navegador) {
    val capitulos = manual.capitulos()
    val capitulo = capitulos[indice]
    PaginaInterna(capitulo.titulo(), navegador::voltar) {
        capitulo.blocos().forEach { Desenho(it) }
        capitulos.getOrNull(indice + 1)?.let {
            BotaoPrincipal(t(R.string.proximo_x, it.titulo()), Modifier.fillMaxWidth()) {
                navegador.trocar("manual/${indice + 1}")
            }
        }
        capitulos.getOrNull(indice - 1)?.let {
            BotaoSuave(t(R.string.anterior_x, it.titulo()), Modifier.fillMaxWidth()) {
                navegador.trocar("manual/${indice - 1}")
            }
        }
    }
}

@Composable
private fun Desenho(bloco: Bloco) {
    when (bloco.tipo()) {
        Bloco.Tipo.SUBTITULO -> Secao(bloco.texto())
        Bloco.Tipo.MARCADORES -> Itens(bloco) { "•" }
        Bloco.Tipo.NUMEROS -> Itens(bloco) { "${it + 1}." }
        Bloco.Tipo.TABELA -> Tabela(bloco)
        else -> Paragrafo(bloco.texto())
    }
}

@Composable
private fun Paragrafo(texto: String, modifier: Modifier = Modifier) =
    Text(comNegrito(texto), modifier, style = MaterialTheme.typography.bodyLarge)

@Composable
private fun Itens(bloco: Bloco, marca: (Int) -> String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        bloco.linhas().forEachIndexed { indice, linha ->
            Row {
                Paragrafo(marca(indice), Modifier.widthIn(min = 26.dp))
                Paragrafo(linha.first(), Modifier.weight(1f))
            }
        }
    }
}

/** Uma tabela larga não cabe no celular: cada linha vira um bloco, com o nome das colunas. */
@Composable
private fun Tabela(bloco: Bloco) {
    val colunas = bloco.linhas().first()
    GrupoDeLinhas(bloco.linhas().drop(1)) { linha ->
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(comNegrito(linha.first()), style = MaterialTheme.typography.titleSmall)
            linha.drop(1).forEachIndexed { indice, valor ->
                val texto = if (linha.size == 2) valor else "**${colunas[indice + 1]}:** $valor"
                Text(
                    comNegrito(texto),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun comNegrito(texto: String): AnnotatedString = buildAnnotatedString {
    texto.split("**").forEachIndexed { indice, trecho ->
        if (indice % 2 == 0) append(trecho)
        else withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(trecho) }
    }
}
