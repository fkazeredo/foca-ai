package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.saida.Saida
import com.fksoftwares.focaai.domain.shared.Dinheiro
import java.time.LocalTime
import java.util.UUID

private val ValoresRapidos = listOf(10L, 20L, 30L, 50L)

@Composable
fun RuaTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.rua.carregar()
        ambiente.tudo.carregar()
        onPauseOrDispose {}
    }
    val estado = ambiente.rua.estado().observar()
    val aberta = estado?.aberta?.orElse(null)
    PaginaInterna(
        "Modo Rua",
        navegador::voltar,
        acoes = {
            if (aberta != null)
                BotaoSuave("Encerrar") { ambiente.rua.encerrar { navegador.aba("hoje") } }
        },
    ) {
        if (estado == null) return@PaginaInterna
        if (aberta == null) Combinar(ambiente, estado.ultima.orElse(null))
        else NaRua(ambiente, navegador, aberta)
    }
}

@Composable
private fun Combinar(ambiente: Ambiente, ultima: Saida?) {
    var limite by rememberSaveable {
        mutableLongStateOf(ultima?.orcamento()?.limite()?.emCentavos() ?: 0)
    }
    var reserva by rememberSaveable {
        mutableLongStateOf(ultima?.orcamento()?.reserva()?.emCentavos() ?: 0)
    }
    var volta by rememberSaveable {
        mutableStateOf(ultima?.volta()?.toLocalTime() ?: LocalTime.of(23, 0))
    }
    var intervalo by rememberSaveable { mutableStateOf(ultima?.minutosEntreLembretes() ?: 45) }
    var combinado by rememberSaveable { mutableStateOf(ultima?.combinado().orEmpty()) }
    val pedirNotificacao = pedidoDeNotificacao()
    fun ligar() {
        pedirNotificacao()
        ambiente.rua.iniciar(limite, reserva, volta, combinado, intervalo)
    }
    Apoio(
        if (ultima == null) "Combine agora, com calma. Na rua você só confere."
        else "Tudo como da última vez. Mude o que quiser."
    )
    BotaoPrincipal("Ligar Modo Rua", Modifier.fillMaxWidth(), aoTocar = ::ligar)
    EscolhaDeValor("Quanto posso gastar", limite, "Sem limite") { limite = it }
    EscolhaDeValor("Guardar para a volta", reserva, "Nada") { reserva = it }
    EscolhaDeHora("Voltar às", volta) { if (it != null) volta = it }
    Text("Lembrar a cada", style = MaterialTheme.typography.titleSmall)
    Opcoes(listOf(30, 45, 60, 90).map { it to duracao(it.toLong()) }, intervalo) { intervalo = it }
    CampoDeTexto(combinado, "Um combinado comigo (opcional)", linhas = 2) { combinado = it }
    Apoio("Os lembretes são discretos: nunca falam de dinheiro nem do seu combinado.")
}

@Composable
private fun NaRua(ambiente: Ambiente, navegador: Navegador, saida: Saida) {
    var recibo by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var outroValor by rememberSaveable { mutableStateOf(false) }
    fun gastar(centavos: Long) {
        ambiente.rua.gastar(recibo, centavos)
        recibo = UUID.randomUUID().toString()
    }
    Disponivel(saida)
    if (saida.combinado().isNotEmpty())
        Destaque {
            Text("Você combinou", style = MaterialTheme.typography.labelMedium)
            Text(saida.combinado(), style = MaterialTheme.typography.titleMedium)
        }
    Secao("Gastei agora")
    ValoresRapidos.chunked(2).forEach { par ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            par.forEach { reais ->
                FilledTonalButton(
                    { gastar(reais * 100) },
                    Modifier.weight(1f).heightIn(min = 60.dp),
                ) {
                    Text("R$ $reais", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
    BotaoDeTexto("Outro valor", Modifier.fillMaxWidth()) { outroValor = true }
    val linhas =
        listOfNotNull(
            Triple(Icons.Rounded.Home, "Volta combinada", saida.volta().hora()),
            saida.orcamento().reserva().takeIf { it.positivo() }?.let {
                Triple(Icons.Rounded.Savings, "Guardado para voltar", it.texto())
            },
        )
    GrupoDeLinhas(linhas) { (icone, nome, valor) ->
        Linha(
            nome,
            inicio = { Icon(icone, null, tint = MaterialTheme.colorScheme.primary) },
            fim = { Text(valor, style = MaterialTheme.typography.labelLarge) },
        )
    }
    ListasAbertas(ambiente, navegador)
    BotaoPrincipal("Um minuto antes de decidir", Modifier.fillMaxWidth()) {
        navegador.ir("minuto")
    }
    if (outroValor)
        DialogoDeValor("Quanto foi?", { outroValor = false }) {
            gastar(it)
            outroValor = false
        }
}

/** O que a pessoa saiu para comprar, a um toque. */
@Composable
private fun ListasAbertas(ambiente: Ambiente, navegador: Navegador) {
    val tudo = ambiente.tudo.estado().observar() ?: return
    val listas =
        tudo.itens
            .filter { it.tipo() == TipoDeItem.LISTA && it.aberto(tudo.hoje) }
            .map { ItemDoDia(it, tudo.hoje) }
    if (listas.isEmpty()) return
    Secao("Suas listas")
    GrupoDeLinhas(listas) { lista ->
        Linha(
            lista.titulo(),
            detalhe = lista.detalhes().joinToString(", "),
            aoTocar = { navegador.ir(lista.rota()) },
            fim = { Seta() },
        )
    }
}

@Composable
private fun Disponivel(saida: Saida) {
    val temLimite = saida.orcamento().temLimite()
    val disponivel = saida.disponivel()
    val total = saida.orcamento().paraGastar().emCentavos()
    val fracao =
        if (!temLimite || total == 0L) 0f
        else (disponivel.emCentavos() / total.toFloat()).coerceIn(0f, 1f)
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    val cor = cores.destaque.fundo
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.widthIn(max = 250.dp).fillMaxWidth(0.74f).aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val grossura = 18.dp.toPx()
                val area = Size(size.width - grossura, size.height - grossura)
                val canto = Offset(grossura / 2, grossura / 2)
                val traco = Stroke(grossura, cap = StrokeCap.Round)
                drawArc(trilho, 0f, 360f, false, canto, area, style = traco)
                if (fracao > 0) drawArc(cor, -90f, 360f * fracao, false, canto, area, style = traco)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Apoio(
                    when {
                        !temLimite -> "Gastos até agora"
                        disponivel.negativo() -> "Passou em"
                        else -> "Ainda dá para gastar"
                    }
                )
                Text(
                    when {
                        !temLimite -> saida.gasto()
                        disponivel.negativo() -> Dinheiro.ZERO.subtrair(disponivel)
                        else -> disponivel
                    }.texto(),
                    style = MaterialTheme.typography.displaySmall,
                    maxLines = 1,
                )
                if (temLimite) Apoio("de ${saida.orcamento().paraGastar().texto()}")
            }
        }
    }
}
