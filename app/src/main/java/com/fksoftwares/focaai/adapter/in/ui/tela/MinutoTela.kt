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
import com.fksoftwares.focaai.R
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
    LaunchedEffect(ambiente) { ambiente.item.registrarPausa() }
    LifecycleResumeEffect(ambiente) {
        ambiente.rua.carregar()
        onPauseOrDispose {}
    }
    combinado =
        ambiente.rua.estado().observar()?.aberta?.map { it.combinado() }?.orElse("").orEmpty()
    fun pausar(segundos: Int) {
        fimDaPausa = System.currentTimeMillis() + segundos * 1000L
    }
    PaginaInterna(t(R.string.um_minuto), navegador::voltar) {
        val atual = reflexao
        when {
            fimDaPausa > 0 -> Pausa(fimDaPausa, { fimDaPausa = 0 }, navegador::voltar) {
                pausar(120)
            }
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
    Text(t(R.string.voce_nao_precisa_decidir_agora), style = MaterialTheme.typography.headlineSmall)
    BotaoPrincipal(t(R.string.so_quero_uma_pausa), Modifier.fillMaxWidth(), aoTocar = aoPausar)
    Apoio(t(R.string.ou_conte_o_que_esta_acontecendo))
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
        reflexao.perguntaAtual().orElse(null)?.let { reflexao.caminho().pergunta(it) }.orEmpty(),
        Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.headlineMedium,
    )
    if (combinado.isNotEmpty())
        Destaque {
            Text(
                t(R.string.antes_de_sair_voce_combinou),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(combinado, style = MaterialTheme.typography.titleMedium)
        }
    BotaoSuave(t(R.string.sim), Modifier.fillMaxWidth()) { aoResponder(Resposta.SIM) }
    BotaoSuave(t(R.string.nao), Modifier.fillMaxWidth()) { aoResponder(Resposta.NAO) }
    BotaoSuave(t(R.string.nao_sei), Modifier.fillMaxWidth()) { aoResponder(Resposta.NAO_SEI) }
    BotaoDeTexto(t(R.string.pular_as_perguntas), aoTocar = aoPular)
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
        if (reflexao.podeEsperar()) t(R.string.voce_disse_que_da_para_esperar)
        else t(R.string.qual_escolha_vai_fazer_sentido_amanha),
        style = MaterialTheme.typography.headlineSmall,
    )
    if (reflexao.caminho() == Caminho.COMPRAR) {
        Apoio(t(R.string.salve_aqui_e_o_app_pergunta))
        CampoDeTexto(nome, t(R.string.o_que_voce_quer), ditado = true) { nome = it }
        EscolhaDeValor(t(R.string.quanto_custa), preco) { preco = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val semNome = t(R.string.decidir_com_calma)
            listOf(
                24 to t(R.string.amanha),
                48 to t(R.string.em_2_dias),
            ).forEach { (horas, texto) ->
                BotaoSuave(texto, Modifier.weight(1f)) {
                    ambiente.item.guardarDesejo(
                        nome.ifBlank { semNome },
                        Dinheiro.centavos(preco),
                        horas,
                        navegador::voltar,
                    )
                }
            }
        }
    }
    BotaoPrincipal(t(R.string.esperar_5_minutos), Modifier.fillMaxWidth(), aoTocar = aoEsperar)
    BotaoDeTexto(t(R.string.ja_decidi), aoTocar = navegador::voltar)
}

@Composable
private fun Pausa(
    fim: Long,
    aoVoltar: () -> Unit,
    aoEncerrar: () -> Unit,
    aoEsperarMais: () -> Unit,
) {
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
            t(R.string.onde_voce_sente_isso_no_corpo),
            style = MaterialTheme.typography.headlineSmall,
        )
        Apoio(t(R.string.respire_normalmente_e_so_observe_veja))
        BotaoDeTexto(t(R.string.voltar), aoTocar = aoVoltar)
        return
    }
    Text(t(R.string.como_esta_agora), style = MaterialTheme.typography.headlineSmall)
    BotaoPrincipal(t(R.string.melhor_posso_seguir), Modifier.fillMaxWidth(), aoTocar = aoEncerrar)
    BotaoSuave(t(R.string.esperar_mais_2_minutos), Modifier.fillMaxWidth(), aoTocar = aoEsperarMais)
    BotaoDeTexto(t(R.string.pensar_com_perguntas), aoTocar = aoVoltar)
}
