package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.diario.RegistroDoDia
import com.fksoftwares.focaai.domain.diario.RegistroDoDia.Nivel
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalDate

@Composable
fun DiarioTela(ambiente: Ambiente, navegador: Navegador) {
    var aba by rememberSaveable { mutableStateOf("dia") }
    LaunchedEffect(ambiente) { ambiente.historico.carregarDiario() }
    PaginaInterna(t(R.string.diario_e_observacoes), navegador::voltar) {
        Segmentos(
            listOf("dia" to t(R.string.como_foi_o_dia), "observacoes" to t(R.string.observacoes)),
            aba,
        ) {
            aba = it
        }
        if (aba == "dia") ComoFoiODia(ambiente) else Observacoes(ambiente)
    }
}

@Composable
private fun ComoFoiODia(ambiente: Ambiente) {
    var humor by rememberSaveable { mutableStateOf<Nivel?>(null) }
    var energia by rememberSaveable { mutableStateOf<Nivel?>(null) }
    var sono by rememberSaveable { mutableIntStateOf(0) }
    var nota by rememberSaveable { mutableStateOf("") }
    val dias = ambiente.historico.dias().observar().orEmpty()
    val niveis = Nivel.entries.map { it to it.nome() }
    Apoio(t(R.string.preencha_so_o_que_quiser))
    Text(t(R.string.humor), style = MaterialTheme.typography.titleSmall)
    Segmentos(niveis, humor) { humor = if (humor == it) null else it }
    Text(t(R.string.energia), style = MaterialTheme.typography.titleSmall)
    Segmentos(niveis, energia) { energia = if (energia == it) null else it }
    EscolhaDeDuracao(
        t(R.string.quanto_dormi),
        sono,
        listOf(300, 360, 420, 450, 480, 540),
        Icons.Rounded.Bedtime,
        t(R.string.nao_anotar),
    ) {
        sono = it
    }
    CampoDeTexto(nota, t(R.string.quer_escrever_algo), linhas = 3) { nota = it }
    BotaoPrincipal(t(R.string.salvar), Modifier.fillMaxWidth()) {
        ambiente.historico.salvarDia(
            {
                RegistroDoDia(LocalDate.now(), humor, energia, sono.takeIf { it > 0 }, nota)
            }
        ) {
            humor = null
            energia = null
            sono = 0
            nota = ""
        }
    }
    if (dias.isEmpty()) return
    Secao(t(R.string.dias_anteriores))
    GrupoDeLinhas(dias) { dia ->
        Linha(
            dia.dia().curto(),
            detalhe =
                listOfNotNull(
                        dia.humor().orElse(null)?.let { t(R.string.humor_x, it.nome()) },
                        dia.energia().orElse(null)?.let { t(R.string.energia_x, it.nome()) },
                        dia.minutosDeSono().takeIf { it.isPresent }?.let {
                            t(R.string.x_de_sono, duracao(it.asInt.toLong()))
                        },
                        dia.nota().ifBlank { null },
                    )
                    .joinToString(", "),
        )
    }
}

@Composable
private fun Nivel.nome() =
    when (this) {
        Nivel.BAIXO -> t(R.string.baixo)
        Nivel.MEDIO -> t(R.string.medio)
        Nivel.ALTO -> t(R.string.alto)
    }

@Composable
private fun Observacoes(ambiente: Ambiente) {
    var texto by rememberSaveable { mutableStateOf("") }
    var escolhidas by remember { mutableStateOf(setOf<Id>()) }
    val observacoes = ambiente.historico.observacoes().observar().orEmpty()
    val exportar =
        rememberLauncherForActivityResult(CreateDocument("application/pdf")) {
            if (it != null) ambiente.historico.exportarObservacoes(escolhidas, it.toString())
        }
    val arquivo = t(R.string.arquivo_das_observacoes)
    Apoio(t(R.string.anote_o_que_voce_quer_contar))
    CampoDeTexto(texto, t(R.string.o_que_aconteceu), linhas = 3) { texto = it }
    BotaoPrincipal(t(R.string.salvar), Modifier.fillMaxWidth(), ativo = texto.isNotBlank()) {
        ambiente.historico.observar(texto)
        texto = ""
    }
    if (observacoes.isEmpty()) return
    GrupoDeLinhas(observacoes) { observacao ->
        val marcada = observacao.id() in escolhidas
        fun alternar() {
            escolhidas = if (marcada) escolhidas - observacao.id() else escolhidas + observacao.id()
        }
        Linha(
            observacao.texto(),
            detalhe = observacao.dia().curto(),
            aoTocar = ::alternar,
            inicio = { Checkbox(marcada, { alternar() }) },
            fim = {
                IconButton({
                    escolhidas = escolhidas - observacao.id()
                    ambiente.historico.excluirObservacao(observacao.id())
                }) {
                    Icon(Icons.Rounded.Delete, t(R.string.excluir_observacao))
                }
            },
        )
    }
    if (escolhidas.isNotEmpty())
        BotaoSuave(t(R.string.exportar_escolhidas_em_pdf), Modifier.fillMaxWidth()) {
            exportar.launch(arquivo)
        }
}
