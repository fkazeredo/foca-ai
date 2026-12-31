package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Hoje
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.shared.Prioridade
import com.fksoftwares.focaai.domain.tarefa.Tarefa

private const val MAXIMO_NA_LISTA = 5

@Composable
fun HojeTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        onPauseOrDispose {}
    }
    val hoje = ambiente.hoje.estado().observar() ?: return
    PaginaDeAba(
        "Hoje",
        sobre = hoje.agora().toLocalDate().longo(),
        acoes = {
            Surface(
                { navegador.ir("minuto") },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Row(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Air, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Um minuto", style = MaterialTheme.typography.labelMedium)
                }
            }
            IconButton({ navegador.ir("ajustes") }) { Icon(Icons.Rounded.Settings, "Ajustes") }
        },
    ) {
        if (hoje.naRua()) item(key = "rua") { FaixaDaRua(navegador) }
        item(key = "agora") { Agora(hoje, ambiente, navegador) }
        comHora(hoje, ambiente, navegador)
        quandoDer(hoje, ambiente, navegador)
        if (!hoje.essencial()) pendencias(hoje, navegador)
        else
            item(key = "essencial") {
                BotaoDeTexto("Modo Essencial ligado. Mostrar tudo") { ambiente.hoje.mostrarTudo() }
            }
    }
}

@Composable
private fun FaixaDaRua(navegador: Navegador) {
    Destaque {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, null)
            Text(
                "Modo Rua ligado",
                Modifier.weight(1f).padding(horizontal = 12.dp),
                style = MaterialTheme.typography.titleSmall,
            )
            BotaoSuave("Abrir") { navegador.ir("rua") }
        }
    }
}

@Composable
private fun Agora(hoje: Hoje, ambiente: Ambiente, navegador: Navegador) {
    val sessao = hoje.sessao().orElse(null)
    val item = hoje.proximaAcao().orElse(null)
    Surface(
        Modifier.fillMaxWidth().alvo("agora"),
        shape = MaterialTheme.shapes.extraLarge,
        color = cores.agora.fundo,
        contentColor = cores.agora.texto,
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = cores.destaque.fundo,
                    contentColor = cores.destaque.texto,
                ) {
                    Text(
                        if (sessao == null) "Agora" else if (sessao.pausada()) "Pausado" else "Em foco",
                        Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Text(
                    tempoLivre(hoje),
                    Modifier.weight(1f).padding(start = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = cores.agoraSuave,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    sessao?.titulo() ?: item?.titulo() ?: "Nada para agora",
                    style = MaterialTheme.typography.headlineSmall,
                )
                val apoio =
                    when {
                        sessao != null -> "Continue de onde parou"
                        item == null -> "Crie uma tarefa ou aproveite o intervalo."
                        else -> item.proximoPasso().map { "Próximo passo: $it" }.orElse(null)
                    }
                if (apoio != null) Text(apoio, color = cores.agoraSuave)
            }
            when {
                sessao != null ->
                    BotaoDoCartao("Voltar ao foco", Modifier.fillMaxWidth()) {
                        navegador.aba("foco")
                    }
                item == null ->
                    BotaoDoCartao("Criar", Modifier.fillMaxWidth()) { navegador.ir("criar") }
                else -> AcoesDoItem(item, ambiente, navegador)
            }
        }
    }
}

@Composable
private fun AcoesDoItem(item: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    val pedirNotificacao = pedidoDeNotificacao()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BotaoDoCartao("Começar", Modifier.fillMaxWidth().alvo("comecar"), Icons.Rounded.PlayArrow) {
            pedirNotificacao()
            ambiente.foco.comecar(item) { navegador.aba("foco") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ContornoDoCartao("Já fiz", Modifier.weight(1f)) { ambiente.hoje.concluir(item) }
            ContornoDoCartao("Estou travado", Modifier.weight(1.3f)) {
                navegador.ir(
                    if (item.tipo() == ItemDoDia.Tipo.TAREFA) "travado/${item.id()}" else "travado"
                )
            }
        }
    }
}

@Composable
private fun BotaoDoCartao(
    texto: String,
    modifier: Modifier = Modifier,
    icone: androidx.compose.ui.graphics.vector.ImageVector? = null,
    aoTocar: () -> Unit,
) {
    Button(
        aoTocar,
        modifier.heightIn(min = 56.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = cores.agora.texto,
                contentColor = cores.agora.fundo,
            ),
    ) {
        if (icone != null) Icon(icone, null, Modifier.padding(end = 8.dp))
        Text(texto)
    }
}

@Composable
private fun ContornoDoCartao(texto: String, modifier: Modifier, aoTocar: () -> Unit) {
    OutlinedButton(
        aoTocar,
        modifier.heightIn(min = 52.dp),
        border = BorderStroke(2.dp, cores.agoraSuave.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = cores.agora.texto),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
    ) {
        Text(texto, maxLines = 1)
    }
}

private fun tempoLivre(hoje: Hoje): String {
    val livres = hoje.minutosLivres()
    if (!livres.isPresent) return ""
    return if (livres.asLong == 0L) "Compromisso chegando" else "${duracao(livres.asLong)} livre"
}

private fun LazyListScope.comHora(hoje: Hoje, ambiente: Ambiente, navegador: Navegador) {
    val itens =
        hoje.dia().comHora().filter { !it.feito() }.filter { item ->
            item.tipo() != ItemDoDia.Tipo.COMPROMISSO ||
                item.termina().filter { it.isAfter(hoje.agora()) }.isPresent
        }
    if (itens.isEmpty()) return
    item(key = "titulo-hora") { Secao("Com hora marcada") }
    item(key = "com-hora") {
        GrupoDeLinhas(itens.take(MAXIMO_NA_LISTA)) { ItemComHora(it, ambiente, navegador) }
    }
}

@Composable
private fun ItemComHora(item: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    val par =
        when (item.tipo()) {
            ItemDoDia.Tipo.COMPROMISSO -> cores.compromisso
            ItemDoDia.Tipo.ROTINA -> cores.rotina
            else -> cores.tarefa
        }
    val detalhe =
        item.sai().map { "Sair às ${it.hora()}" }.orElse(null)
            ?: item.termina().map { "Até ${it.hora()}" }.orElse(null)
    Linha(
        item.titulo(),
        detalhe = detalhe,
        aoTocar = { navegador.ir(item.rota()) },
        inicio = {
            Text(
                item.comeca().get().hora(),
                Modifier.width(50.dp),
                style = MaterialTheme.typography.labelLarge,
            )
            Surface(Modifier.width(8.dp).height(36.dp), shape = CircleShape, color = par.texto) {
                Box(Modifier.size(1.dp))
            }
        },
        fim = {
            if (item.tipo() != ItemDoDia.Tipo.COMPROMISSO)
                CirculoDeConcluir(false, item.titulo()) { ambiente.hoje.concluir(item) }
            else if (item.sai().isPresent) BotaoDeTexto("Vou sair") { navegador.ir("rua") }
        },
    )
}

fun ItemDoDia.rota(): String =
    when (tipo()) {
        ItemDoDia.Tipo.TAREFA -> "tarefa/${id()}"
        ItemDoDia.Tipo.ROTINA -> "rotina/${id()}/${dia()}"
        else -> "compromisso-form/${id()}/${dia()}"
    }

private fun LazyListScope.quandoDer(hoje: Hoje, ambiente: Ambiente, navegador: Navegador) {
    val proxima = hoje.proximaAcao().map { it.id() }.orElse(null)
    val doDia =
        hoje.dia().itens().filter { item ->
            item.comeca().isEmpty && !item.feito() && item.id() != proxima &&
                (!hoje.essencial() || item.prioridade() == Prioridade.ESSENCIAL)
        }
    val semData = if (hoje.essencial()) emptyList() else hoje.semData()
    if (doDia.isEmpty() && semData.isEmpty()) return
    item(key = "titulo-quando") { Secao("Quando der") }
    item(key = "quando-der") {
        val linhas: List<Any> = (doDia + semData).take(MAXIMO_NA_LISTA)
        GrupoDeLinhas(linhas, Modifier.alvo("quando-der")) { linha ->
            if (linha is ItemDoDia)
                LinhaDeFazer(linha.titulo(), linha.proximoPasso().orElse(null), {
                    navegador.ir(linha.rota())
                }) {
                    ambiente.hoje.concluir(linha)
                }
            else if (linha is Tarefa)
                LinhaDeFazer(linha.titulo(), linha.proximoPasso().orElse(null), {
                    navegador.ir("tarefa/${linha.id()}")
                }) {
                    ambiente.hoje.concluirTarefa(linha.id())
                }
        }
    }
    if (doDia.size + semData.size > MAXIMO_NA_LISTA)
        item(key = "ver-todas") {
            BotaoDeTexto("Ver todas as tarefas") { navegador.aba("listas") }
        }
}

@Composable
private fun LinhaDeFazer(
    titulo: String,
    passo: String?,
    aoAbrir: () -> Unit,
    aoConcluir: () -> Unit,
) {
    Linha(
        titulo,
        detalhe = passo,
        aoTocar = aoAbrir,
        inicio = { CirculoDeConcluir(false, titulo, aoConcluir) },
    )
}

private fun LazyListScope.pendencias(hoje: Hoje, navegador: Navegador) {
    val feitos = hoje.dia().itens().count { it.feito() }
    val linhas =
        listOfNotNull(
            hoje.deAntes().size.takeIf { it > 0 }?.let {
                Triple("Ficou de antes", "$it para decidir com calma", "reorganizar")
            },
            hoje.paraRever().size.takeIf { it > 0 }?.let {
                Triple("Compras para decidir", "$it esperando você", "listas/compras")
            },
            feitos.takeIf { it > 0 }?.let { Triple("Feito hoje", "$it", "historico") },
        )
    if (linhas.isEmpty()) return
    item(key = "pendencias") {
        GrupoDeLinhas(linhas) { (titulo, detalhe, rota) ->
            Linha(
                titulo,
                detalhe = detalhe,
                aoTocar = {
                    if (rota == "historico") navegador.aba(rota) else navegador.ir(rota)
                },
                inicio = {
                    when (rota) {
                        "reorganizar" -> Selo(Icons.Rounded.History, cores.alarme)
                        "historico" -> Selo(Icons.Rounded.TaskAlt, cores.rotina)
                        else -> Selo(Icons.Rounded.ShoppingBag, cores.compra)
                    }
                },
                fim = { Seta() },
            )
        }
    }
}
