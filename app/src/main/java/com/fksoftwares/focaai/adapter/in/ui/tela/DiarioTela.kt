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
    PaginaInterna("Diário e observações", navegador::voltar) {
        Segmentos(listOf("dia" to "Como foi o dia", "observacoes" to "Observações"), aba) {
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
    Apoio("Preencha só o que quiser.")
    Text("Humor", style = MaterialTheme.typography.titleSmall)
    Opcoes(Niveis, humor) { humor = if (humor == it) null else it }
    Text("Energia", style = MaterialTheme.typography.titleSmall)
    Opcoes(Niveis, energia) { energia = if (energia == it) null else it }
    EscolhaDeDuracao(
        "Quanto dormi",
        sono,
        listOf(300, 360, 420, 450, 480, 540),
        Icons.Rounded.Bedtime,
        "Não anotar",
    ) {
        sono = it
    }
    CampoDeTexto(nota, "Quer escrever algo?", linhas = 3) { nota = it }
    BotaoPrincipal("Guardar", Modifier.fillMaxWidth()) {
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
    Secao("Dias anteriores")
    GrupoDeLinhas(dias) { dia ->
        Linha(
            dia.dia().curto(),
            detalhe =
                listOfNotNull(
                        dia.humor().map { "Humor ${nome(it)}" }.orElse(null),
                        dia.energia().map { "energia ${nome(it)}" }.orElse(null),
                        dia.minutosDeSono().takeIf { it.isPresent }?.let {
                            "${duracao(it.asInt.toLong())} de sono"
                        },
                        dia.nota().ifBlank { null },
                    )
                    .joinToString(", "),
        )
    }
}

private val Niveis = Nivel.entries.map { it to nome(it).replaceFirstChar(Char::uppercase) }

private fun nome(nivel: Nivel) =
    when (nivel) {
        Nivel.BAIXO -> "baixo"
        Nivel.MEDIO -> "médio"
        Nivel.ALTO -> "alto"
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
    Apoio("Guarde o que quer lembrar de contar ou perguntar a alguém.")
    CampoDeTexto(texto, "O que aconteceu?", linhas = 3) { texto = it }
    BotaoPrincipal("Guardar", Modifier.fillMaxWidth(), ativo = texto.isNotBlank()) {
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
                    Icon(Icons.Rounded.Delete, "Excluir observação")
                }
            },
        )
    }
    if (escolhidas.isNotEmpty())
        BotaoSuave("Exportar escolhidas em PDF", Modifier.fillMaxWidth()) {
            exportar.launch("foca_ai_observacoes.pdf")
        }
}
