package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.decisao.Caminho
import com.fksoftwares.focaai.domain.decisao.Reflexao
import com.fksoftwares.focaai.domain.decisao.Resposta
import com.fksoftwares.focaai.domain.shared.Dinheiro
import kotlinx.coroutines.delay

/** Uma pausa antes de decidir. Uma pergunta por vez e nenhuma digitação obrigatória. */
@Composable
fun MinutoTela(ambiente: Ambiente, navegador: Navegador) {
    var reflexao by remember { mutableStateOf<Reflexao?>(null) }
    var fimDaPausa by rememberSaveable { mutableLongStateOf(0) }
    var combinado by remember { mutableStateOf("") }
    LaunchedEffect(ambiente) { ambiente.listas.registrarPausa() }
    LifecycleResumeEffect(ambiente) {
        ambiente.rua.carregar()
        onPauseOrDispose {}
    }
    combinado = ambiente.rua.estado().observar()?.aberta?.map { it.combinado() }?.orElse("").orEmpty()
    fun pausar(segundos: Int) {
        fimDaPausa = System.currentTimeMillis() + segundos * 1000L
    }
    PaginaInterna("Um minuto", navegador::voltar) {
        val atual = reflexao
        when {
            fimDaPausa > 0 -> Pausa(fimDaPausa, { fimDaPausa = 0 }, navegador::voltar) { pausar(120) }
            atual == null -> Escolher({ reflexao = Reflexao.sobre(it) }) { pausar(90) }
            !atual.terminou() ->
                Pergunta(atual, combinado, { reflexao = atual.responder(it) }) {
                    reflexao = atual.pular()
                }
            else -> Decidir(ambiente, navegador, atual) { pausar(300) }
        }
    }
}

@Composable
private fun Escolher(aoEscolher: (Caminho) -> Unit, aoPausar: () -> Unit) {
    Text("Você não precisa decidir agora.", style = MaterialTheme.typography.headlineSmall)
    BotaoPrincipal("Só quero uma pausa", Modifier.fillMaxWidth(), aoTocar = aoPausar)
    Apoio("Ou conte o que está acontecendo:")
    GrupoDeLinhas(Caminho.entries) {
        Linha(it.nome(), aoTocar = { aoEscolher(it) }, fim = { Seta() })
    }
}

@Composable
private fun Pergunta(
    reflexao: Reflexao,
    combinado: String,
    aoResponder: (Resposta) -> Unit,
    aoPular: () -> Unit,
) {
    if (reflexao.respondidas() == 0) Apoio(reflexao.caminho().orientacao())
    Text(
        reflexao.perguntaAtual().orElse(""),
        Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.headlineMedium,
    )
    if (combinado.isNotEmpty())
        Destaque {
            Text("Antes de sair, você combinou", style = MaterialTheme.typography.labelMedium)
            Text(combinado, style = MaterialTheme.typography.titleMedium)
        }
    BotaoSuave("Sim", Modifier.fillMaxWidth()) { aoResponder(Resposta.SIM) }
    BotaoSuave("Não", Modifier.fillMaxWidth()) { aoResponder(Resposta.NAO) }
    BotaoSuave("Não sei", Modifier.fillMaxWidth()) { aoResponder(Resposta.NAO_SEI) }
    BotaoDeTexto("Pular as perguntas", aoTocar = aoPular)
}

@Composable
private fun Decidir(
    ambiente: Ambiente,
    navegador: Navegador,
    reflexao: Reflexao,
    aoEsperar: () -> Unit,
) {
    var nome by rememberSaveable { mutableStateOf("") }
    var preco by rememberSaveable { mutableLongStateOf(0) }
    Text(
        if (reflexao.podeEsperar()) "Você disse que dá para esperar."
        else "Qual escolha vai fazer sentido amanhã?",
        style = MaterialTheme.typography.headlineSmall,
    )
    if (reflexao.caminho() == Caminho.COMPRAR) {
        Apoio("Guarde a compra e o app pergunta de novo depois.")
        CampoDeTexto(nome, "O que você quer comprar?", ditado = true) { nome = it }
        EscolhaDeValor("Preço", preco) { preco = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(24 to "1 dia", 48 to "2 dias").forEach { (horas, texto) ->
                BotaoSuave("Rever em $texto", Modifier.weight(1f)) {
                    ambiente.listas.guardarDesejo(
                        nome.ifBlank { "Compra para pensar" },
                        Dinheiro.centavos(preco),
                        horas,
                        navegador::voltar,
                    )
                }
            }
        }
    }
    BotaoPrincipal("Esperar 5 minutos", Modifier.fillMaxWidth(), aoTocar = aoEsperar)
    BotaoDeTexto("Já decidi", aoTocar = navegador::voltar)
}

@Composable
private fun Pausa(fim: Long, aoVoltar: () -> Unit, aoEncerrar: () -> Unit, aoEsperarMais: () -> Unit) {
    var faltam by remember(fim) { mutableLongStateOf((fim - System.currentTimeMillis()) / 1000) }
    LaunchedEffect(fim) {
        while (faltam > 0) {
            delay(250)
            faltam = maxOf(0, (fim - System.currentTimeMillis()) / 1000)
        }
    }
    Text(
        contagem(faltam),
        Modifier.fillMaxWidth().padding(vertical = 20.dp),
        style = MaterialTheme.typography.displayLarge,
        textAlign = TextAlign.Center,
    )
    if (faltam > 0) {
        Text(
            "Onde você sente essa vontade no corpo?",
            style = MaterialTheme.typography.headlineSmall,
        )
        Apoio("Respire normalmente e só observe. Veja se ela muda enquanto o tempo passa.")
        BotaoDeTexto("Voltar", aoTocar = aoVoltar)
        return
    }
    Text("Como está agora?", style = MaterialTheme.typography.headlineSmall)
    BotaoPrincipal("Melhor, posso seguir", Modifier.fillMaxWidth(), aoTocar = aoEncerrar)
    BotaoSuave("Esperar mais 2 minutos", Modifier.fillMaxWidth(), aoTocar = aoEsperarMais)
    BotaoDeTexto("Pensar com perguntas", aoTocar = aoVoltar)
}
