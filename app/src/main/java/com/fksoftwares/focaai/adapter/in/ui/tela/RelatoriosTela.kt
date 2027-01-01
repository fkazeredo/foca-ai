package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.historico.Periodo
import com.fksoftwares.focaai.domain.historico.Periodo.Tamanho
import com.fksoftwares.focaai.domain.relatorio.Documento
import com.fksoftwares.focaai.domain.relatorio.Modelo
import com.fksoftwares.focaai.domain.relatorio.Secao as Parte
import com.fksoftwares.focaai.domain.shared.Frase
import com.fksoftwares.focaai.domain.shared.Texto
import java.time.LocalDate

/** O que aconteceu e como evoluiu, por semana, mês ou ano. */
@Composable
fun RelatoriosTela(ambiente: Ambiente, navegador: Navegador) {
    var tamanho by rememberSaveable { mutableStateOf(Tamanho.SEMANA) }
    var dia by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var documento by remember { mutableStateOf<Documento?>(null) }
    val periodo = Periodo.de(tamanho, dia)
    LifecycleResumeEffect(ambiente, tamanho, dia) {
        ambiente.relatorio.montar(periodo, Parte.entries.toSet()) { documento = it }
        onPauseOrDispose {}
    }
    PaginaDeAba(t(R.string.relatorios), navegador) {
        item(key = "modo") {
            Segmentos(
                listOf(
                    Tamanho.SEMANA to t(R.string.semana),
                    Tamanho.MES to t(R.string.mes),
                    Tamanho.ANO to t(R.string.ano),
                ),
                tamanho,
            ) {
                tamanho = it
            }
        }
        item(key = "periodo") { SetasDoPeriodo(periodo) { dia = it } }
        item(key = "exportar") {
            BotaoSuave(t(R.string.exportar_relatorio), Modifier.fillMaxWidth().alvo("exportar")) {
                navegador.ir("relatorio-exportar/$tamanho/$dia")
            }
        }
        val partes = documento?.partes().orEmpty()
        val (comDados, semDados) = partes.partition { it.temDados() }
        if (documento != null && comDados.isEmpty())
            item(key = "vazio") {
                Vazio(
                    t(R.string.nada_registrado_aqui),
                    t(R.string.o_relatorio_se_forma_com_o),
                )
            }
        comDados.forEach { parte ->
            item(key = parte.secao().name) { ParteDoRelatorio(parte) }
        }
        if (comDados.isNotEmpty() && semDados.isNotEmpty())
            item(key = "sem-dados") {
                Apoio(
                    t(
                        R.string.sem_dados_neste_periodo_x,
                        semDados.joinToString(", ") { it.titulo() },
                    )
                )
            }
    }
}

/** Escolhe o que sai do app, mostra a prévia e grava onde a pessoa quiser. */
@Composable
fun ExportarRelatorioTela(
    ambiente: Ambiente,
    navegador: Navegador,
    tamanho: String,
    dia: LocalDate,
) {
    val periodo = Periodo.de(Tamanho.valueOf(tamanho), dia)
    var marcadas by rememberSaveable { mutableStateOf(nomes(Modelo.COMPLETO.secoes())) }
    var documento by remember { mutableStateOf<Documento?>(null) }
    val secoes = Parte.entries.filter { it.name in marcadas }.toSet()
    LaunchedEffect(marcadas) { ambiente.relatorio.montar(periodo, secoes) { documento = it } }
    PaginaInterna(
        t(R.string.exportar_relatorio),
        navegador::voltar,
        rodape = { BotoesDeExportar(periodo, secoes, ambiente) },
    ) {
        val modelo = Modelo.entries.firstOrNull { it.secoes() == secoes }
        Secao(t(R.string.modelo))
        Segmentos(
            Modelo.entries.map { it to Texto.de(Frase.valueOf("MODELO_${it.name}")).ler() },
            modelo,
        ) {
            marcadas = nomes(it.secoes())
        }
        Secao(t(R.string.o_que_incluir))
        GrupoDeLinhas(Parte.entries) { parte ->
            val marcada = parte in secoes
            Linha(
                Texto.de(Frase.valueOf("SECAO_${parte.name}")).ler(),
                detalhe =
                    if (parte.reservada()) t(R.string.informacao_pessoal_confira_antes_de_enviar)
                    else null,
                aoTocar = {
                    marcadas = nomes(if (marcada) secoes - parte else secoes + parte)
                },
                inicio = { Checkbox(marcada, null) },
            )
        }
        documento?.let { Previa(it) }
    }
}

private fun nomes(secoes: Set<Parte>) = ArrayList(secoes.map { it.name }.sorted())

@Composable
private fun Previa(documento: Documento) {
    Secao(t(R.string.previa))
    Apoio("${documento.titulo()}. ${documento.periodo()}")
    documento.partes().forEach { ParteDoRelatorio(it) }
    Apoio(documento.rodape())
}

@Composable
private fun BotoesDeExportar(periodo: Periodo, secoes: Set<Parte>, ambiente: Ambiente) {
    val pdf =
        rememberLauncherForActivityResult(CreateDocument("application/pdf")) {
            if (it != null) ambiente.relatorio.exportar(periodo, secoes, it.toString(), true)
        }
    val planilha =
        rememberLauncherForActivityResult(CreateDocument("text/csv")) {
            if (it != null) ambiente.relatorio.exportar(periodo, secoes, it.toString(), false)
        }
    val arquivo = t(R.string.arquivo_do_relatorio, periodo.inicio().toString())
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotaoSuave(
            t(R.string.salvar_planilha),
            Modifier.weight(1f),
            ativo = secoes.isNotEmpty(),
        ) {
            planilha.launch("$arquivo.csv")
        }
        BotaoPrincipal(
            t(R.string.salvar_pdf),
            Modifier.weight(1f),
            ativo = secoes.isNotEmpty(),
        ) {
            pdf.launch("$arquivo.pdf")
        }
    }
}
