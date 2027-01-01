package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo

val Margem = 20.dp

/** Página de uma aba: título grande, Ajustes no topo e lista rolável. */
@Composable
fun PaginaDeAba(
    titulo: String,
    navegador: Navegador,
    sobre: String? = null,
    acoes: @Composable RowScope.() -> Unit = {},
    conteudo: LazyListScope.() -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Margem, end = Margem, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "cabecalho") {
            CabecalhoDeAba(titulo, navegador, sobre, acoes)
        }
        conteudo()
    }
}

@Composable
fun CabecalhoDeAba(
    titulo: String,
    navegador: Navegador,
    sobre: String? = null,
    acoes: @Composable RowScope.() -> Unit = {},
) =
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (sobre != null) Apoio(sobre)
            Text(
                titulo,
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
            )
        }
        acoes()
        IconButton({ navegador.ir("ajustes") }, Modifier.alvo("ajustes")) {
            Icon(Icons.Rounded.Settings, t(R.string.ajustes))
        }
    }

/** Página aberta por cima das abas. O rodapé fica sempre à vista, mesmo com o teclado aberto. */
@Composable
fun PaginaInterna(
    titulo: String,
    aoVoltar: () -> Unit,
    acoes: @Composable RowScope.() -> Unit = {},
    rodape: (@Composable () -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = Margem, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(aoVoltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, t(R.string.voltar)) }
            Text(
                titulo,
                Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            acoes()
        }
        Column(
            Modifier.weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Margem, end = Margem, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = conteudo,
        )
        if (rodape != null)
            Box(Modifier.fillMaxWidth().padding(horizontal = Margem, vertical = 12.dp)) { rodape() }
    }
}

/** Formulário: fechar de um lado, salvar do outro, sempre visíveis. */
@Composable
fun Formulario(
    titulo: String,
    aoFechar: () -> Unit,
    aoSalvar: () -> Unit,
    podeSalvar: Boolean = true,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = Margem, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(aoFechar) { Icon(Icons.Rounded.Close, t(R.string.fechar)) }
            Text(
                titulo,
                Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            Button(
                aoSalvar,
                Modifier.heightIn(min = 48.dp).alvo("salvar"),
                enabled = podeSalvar,
            ) {
                Text(t(R.string.salvar))
            }
        }
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = Margem, end = Margem, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = conteudo,
        )
    }
}
