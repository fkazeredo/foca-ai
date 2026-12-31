package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Hoje
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.dia.ProximaAcao
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.item.Acao
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.shared.Prioridade

private const val MAXIMO_QUANDO_DER = 5

@Composable
fun HojeTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        onPauseOrDispose {}
    }
    var verFeitos by rememberSaveable { mutableStateOf(false) }
    var adiando by remember { mutableStateOf<ItemDoDia?>(null) }
    val hoje = ambiente.hoje.estado().observar() ?: return
    PaginaDeAba(
        "Hoje",
        sobre = hoje.dia().data().longo(),
        acoes = {
            BotaoDestravar(navegador)
            IconButton({ navegador.ir("ajustes") }) { Icon(Icons.Rounded.Settings, "Ajustes") }
        },
    ) {
        if (hoje.naRua()) item(key = "rua") { FaixaDaRua(navegador) }
        item(key = "agora") { Agora(hoje, ambiente, navegador) { adiando = it } }
        hoje.desligadas().forEach { rotina ->
            item(key = "desligada-${rotina.id()}") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Apoio("${rotina.nome().texto()} está desligada hoje", Modifier.weight(1f))
                    BotaoDeTexto("Religar") {
                        ambiente.hoje.religar(rotina, hoje.dia().data())
                    }
                }
            }
        }
        lista("Falta confirmar", hoje.faltaConfirmar(), ambiente, navegador)
        lista("Daqui para frente", hoje.daquiParaFrente(), ambiente, navegador, "daqui")
        quandoDer(hoje, ambiente, navegador)
        if (hoje.essencial())
            item(key = "essencial") {
                BotaoDeTexto("Modo Essencial ligado. Mostrar tudo") { ambiente.hoje.mostrarTudo() }
            }
        else {
            lista("Amanhã", hoje.amanha(), ambiente, navegador)
            if (hoje.deAntes().isNotEmpty())
                item(key = "de-antes") {
                    GrupoDeLinhas(listOf(hoje.deAntes().size)) { quantos ->
                        Linha(
                            "Ficou de antes",
                            detalhe = "$quantos para decidir com calma",
                            aoTocar = { navegador.ir("reorganizar") },
                            inicio = { Selo(Icons.Rounded.History, cores.alarme) },
                            fim = { Seta() },
                        )
                    }
                }
            feitos(hoje, verFeitos, ambiente) { verFeitos = !verFeitos }
        }
    }
    adiando?.let { item ->
        DialogoDeAdiar(item, { adiando = null }) { acao, recado ->
            adiando = null
            ambiente.hoje.adiar(item, acao, recado)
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
private fun Agora(
    hoje: Hoje,
    ambiente: Ambiente,
    navegador: Navegador,
    aoAdiar: (ItemDoDia) -> Unit,
) {
    val sessao = hoje.sessao().orElse(null)
    val proxima = hoje.proximaAcao().orElse(null)
    Surface(
        Modifier.fillMaxWidth().alvo("agora"),
        shape = MaterialTheme.shapes.extraLarge,
        color = cores.agora.fundo,
        contentColor = cores.agora.texto,
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                situacao(hoje, proxima, sessao != null),
                style = MaterialTheme.typography.labelMedium,
                color = cores.agoraSuave,
            )
            Text(
                sessao?.titulo() ?: proxima?.item()?.titulo() ?: "Qual seu próximo objetivo?",
                style = MaterialTheme.typography.headlineSmall,
            )
            when {
                sessao != null ->
                    BotaoDoCartao("Voltar ao foco", Modifier.fillMaxWidth()) {
                        navegador.ir("foco")
                    }
                proxima == null ->
                    BotaoDoCartao("Anotar", Modifier.fillMaxWidth()) { navegador.ir("anotar") }
                else -> Acoes(proxima, ambiente, navegador, aoAdiar)
            }
        }
    }
}

private fun situacao(hoje: Hoje, proxima: ProximaAcao?, emFoco: Boolean): String {
    val livre = hoje.livreAte().map { "Livre até ${it.hora()}" }.orElse("O resto do dia é seu")
    return when {
        emFoco -> "Em foco"
        proxima == null -> livre
        proxima.motivo() == ProximaAcao.Motivo.CHEGOU -> "Agora"
        else -> "$livre. Cabe agora:"
    }
}

@Composable
private fun Acoes(
    proxima: ProximaAcao,
    ambiente: Ambiente,
    navegador: Navegador,
    aoAdiar: (ItemDoDia) -> Unit,
) {
    val item = proxima.item()
    val pedirNotificacao = pedidoDeNotificacao()
    val apoio =
        item.proximoPasso().map { "Próximo passo: $it" }.orElse(null)
            ?: item.detalhes().joinToString(", ").ifEmpty { null }
    if (apoio != null) Text(apoio, color = cores.agoraSuave)
    when (item.tipo()) {
        TipoDeItem.TAREFA ->
            BotaoDoCartao(
                "Começar",
                Modifier.fillMaxWidth().alvo("comecar"),
                Icons.Rounded.PlayArrow,
            ) {
                pedirNotificacao()
                ambiente.foco.comecar(item, MetodoDeFoco.INICIO) { navegador.ir("foco") }
            }
        TipoDeItem.LEMBRETE ->
            BotaoDoCartao("Vou fazer agora", Modifier.fillMaxWidth()) {
                ambiente.hoje.adiar(item, Acao.VOU_AGORA, "Combinado. Volto em 10 minutos.")
            }
        else ->
            BotaoDoCartao(item.tipo().verbo(), Modifier.fillMaxWidth()) {
                ambiente.hoje.concluir(item)
            }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (item.tipo().aceitaAjuda())
            ContornoDoCartao(item.tipo().verbo(), Modifier.weight(1f)) {
                ambiente.hoje.concluir(item)
            }
        if (proxima.motivo() == ProximaAcao.Motivo.CHEGOU)
            ContornoDoCartao("Agora não", Modifier.weight(1f)) { aoAdiar(item) }
        else
            ContornoDoCartao("Destravar", Modifier.weight(1f)) {
                navegador.ir("travado/${item.id()}/${item.dia()}")
            }
    }
}

@Composable
private fun BotaoDoCartao(
    texto: String,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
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
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        Text(texto, maxLines = 1)
    }
}

private fun LazyListScope.lista(
    titulo: String,
    itens: List<ItemDoDia>,
    ambiente: Ambiente,
    navegador: Navegador,
    alvo: String = titulo,
) {
    if (itens.isEmpty()) return
    item(key = "titulo-$titulo") { Secao(titulo) }
    item(key = "lista-$titulo") {
        GrupoDeLinhas(itens, Modifier.alvo(alvo)) { LinhaDoDia(it, ambiente, navegador) }
    }
}

/** Concluir fica à esquerda, longe do botão de anotar. */
@Composable
private fun LinhaDoDia(item: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    Linha(
        item.titulo(),
        detalhe = item.detalhes().joinToString(", "),
        riscado = !item.aberto(),
        aoTocar = { navegador.ir(item.rota()) },
        inicio = {
            CirculoDeConcluir(!item.aberto(), item.titulo()) {
                if (item.aberto()) ambiente.hoje.concluir(item)
                else ambiente.item.reabrir(item, ambiente.hoje::carregar)
            }
        },
        fim = {
            val hora = if (item.aberto()) item.comeca() else item.respondidoEm()
            if (hora.isPresent)
                Text(hora.get().hora(), style = MaterialTheme.typography.labelLarge)
            Surface(
                Modifier.width(6.dp).height(34.dp),
                shape = CircleShape,
                color = item.tipo().par().texto,
            ) {}
        },
    )
}

private fun LazyListScope.quandoDer(hoje: Hoje, ambiente: Ambiente, navegador: Navegador) {
    val emAgora = hoje.proximaAcao().map { it.item().id() }.orElse(null)
    val itens =
        hoje.dia().quandoDer().filter {
            it.id() != emAgora &&
                (!hoje.essencial() ||
                    it.item().plano().detalhes().prioridade() == Prioridade.ESSENCIAL)
        }
    lista("Quando der", itens.take(MAXIMO_QUANDO_DER), ambiente, navegador, "quando-der")
    if (itens.size > MAXIMO_QUANDO_DER)
        item(key = "ver-todas") { BotaoDeTexto("Ver todas") { navegador.aba("tudo") } }
}

private fun LazyListScope.feitos(
    hoje: Hoje,
    aberto: Boolean,
    ambiente: Ambiente,
    aoAlternar: () -> Unit,
) {
    val feitos = hoje.dia().feitos().sortedBy { it.respondidoEm().orElse(hoje.agora()) }
    if (feitos.isEmpty()) return
    item(key = "feitos") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Apoio(
                if (feitos.size == 1) "1 resolvido hoje" else "${feitos.size} resolvidos hoje",
                Modifier.weight(1f),
            )
            BotaoDeTexto(if (aberto) "Esconder" else "Ver", aoTocar = aoAlternar)
        }
    }
    if (aberto)
        item(key = "lista-feitos") {
            GrupoDeLinhas(feitos) { item ->
                Linha(
                    item.titulo(),
                    detalhe =
                        (if (item.feito()) "" else "Pulado, ") +
                            item.respondidoEm().map { it.hora() }.orElse(""),
                    riscado = true,
                    inicio = {
                        CirculoDeConcluir(true, item.titulo()) {
                            ambiente.item.reabrir(item, ambiente.hoje::carregar)
                        }
                    },
                )
            }
        }
}

@Composable
fun DialogoDeAdiar(
    item: ItemDoDia,
    aoFechar: () -> Unit,
    aoEscolher: (Acao, String) -> Unit,
) {
    val opcoes =
        listOf(
            Triple("Em 10 minutos", Acao.EM_10_MIN, "Volto em 10 minutos"),
            if (item.item().plano().repete()) Triple("Em 30 minutos", Acao.EM_30_MIN, "Volto em 30 minutos")
            else Triple("Mais tarde", Acao.MAIS_TARDE, "Volto mais tarde"),
            if (item.item().plano().repete()) Triple("Pular só hoje", Acao.PULAR, "Pulado só hoje")
            else Triple("Amanhã", Acao.AMANHA, "Fica para amanhã"),
        )
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Quando eu volto?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                opcoes.forEach { (nome, acao, recado) ->
                    BotaoSuave(nome, Modifier.fillMaxWidth()) { aoEscolher(acao, recado) }
                }
            }
        },
        confirmButton = { BotaoDeTexto("Cancelar", aoTocar = aoFechar) },
    )
}
