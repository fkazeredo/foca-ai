package com.fksoftwares.focaai.adapter.ui

import android.content.*
import android.os.*
import android.speech.*
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import com.fksoftwares.focaai.adapter.out.*
import com.fksoftwares.focaai.application.*
import com.fksoftwares.focaai.domain.*
import com.google.gson.Gson
import java.time.*
import java.util.*
import kotlinx.coroutines.*

@Composable
fun Tela.Relatorios(s: String) {
    versao
    val scope = rememberCoroutineScope()
    var chave by texto()
    var conteudo by texto()
    var arquivo by texto("PDF")
    var erro by texto()
    val gravar =
        rememberLauncherForActivityResult(CreateDocument("*/*")) { uri ->
            if (uri != null) {
                val snapshot = if (s == "Backup") Gson().toJson(c) else conteudo
                scope.launch {
                    erro =
                        withContext(Dispatchers.IO) {
                            try {
                                if (s == "Backup") Arquivos.copiar(app, uri, chave, snapshot)
                                else Arquivos.exportar(app, uri, snapshot, arquivo == "PDF")
                                "Arquivo salvo"
                            } catch (e: Exception) {
                                "Não foi possível gravar o arquivo."
                            }
                        }
                }
            }
        }
    var restaurado by remember { mutableStateOf<Caderno?>(null) }
    val ler =
        rememberLauncherForActivityResult(OpenDocument()) { uri ->
            if (uri != null)
                scope.launch {
                    try {
                        restaurado =
                            withContext(Dispatchers.IO) { Arquivos.restaurar(app, uri, chave) }
                        erro = ""
                    } catch (e: Exception) {
                        erro = "Confira a senha e o arquivo. Seus dados foram mantidos."
                    }
                }
        }
    if (erro != "") Nota(erro)
    if (s == "Backup") {
        Nota("Guarde a senha separadamente. Sem ela a cópia não pode ser aberta.")
        OutlinedTextField(
            chave,
            { chave = it },
            label = { Text("Senha de pelo menos 10 caracteres") },
            visualTransformation = PasswordVisualTransformation(),
        )
        if (chave.length >= 10) {
            Acao("Criar cópia") { gravar.launch("FocaAi.foca") }
            Link("Escolher cópia para restaurar") { ler.launch(arrayOf("*/*")) }
            restaurado?.let { r ->
                Nota("Substituir os dados atuais por " + r.agenda().todos().size + " itens?")
                Acao("Confirmar substituição") {
                    app.estado = r
                    p.c = r
                    p.atual = null
                    salvar()
                    fechar()
                }
            }
        }
        return
    }
    val registros = c.registros().asReversed()
    if (s == "Diário" || s == "Observações") {
        val diario = s == "Diário"
        var humor by texto()
        var energia by texto()
        var sono by texto()
        var nota by texto()
        var incluir by remember { mutableStateOf(setOf<Caderno.Registro>()) }
        if (diario) {
            Nota("Humor")
            Opcoes(listOf("Baixo", "Neutro", "Bom"), humor) { humor = it }
            Nota("Energia")
            Opcoes(listOf("Baixa", "Média", "Alta"), energia) { energia = it }
            Campo("Horas de sono, por exemplo 7,5", sono) { sono = it }
        }
        Campo(
            if (diario) "Observação opcional" else "O que ocorreu e o que quero perguntar?",
            nota,
            true,
        ) {
            nota = it
        }
        Acao("Guardar no aparelho") {
            tentar {
                val mins =
                    if (sono.isBlank()) -1L
                    else
                        (sono.replace(',', '.').toDouble() * 60).toLong().also {
                            require(it in 0..1440)
                        }
                val detalhe =
                    if (diario) "Humor $humor · Energia $energia · Sono $sono h\n$nota" else nota
                require(detalhe.isNotBlank())
                c.anotar(if (diario) s else "Observação", detalhe, mins)
                salvar()
                nota = ""
            }
        }
        val lista = registros.filter { it.tipo() == if (diario) s else "Observação" }
        if (incluir.isNotEmpty())
            Link("Exportar selecionados em PDF") {
                arquivo = "PDF"
                conteudo = incluir.joinToString("\n\n") { it.dia() + "\n" + it.detalhe() }
                gravar.launch("Selecao.pdf")
            }
        lista.forEach { r ->
            Caixa {
                Chave(r.dia(), r in incluir) { incluir = if (it) incluir + r else incluir - r }
                Text(r.detalhe())
                Link("Apagar") {
                    incluir = incluir - r
                    c.apagar(r)
                    salvar()
                }
            }
        }
        return
    }
    var janela by texto("7 dias")
    Opcoes(listOf("1 dia", "7 dias", "30 dias"), janela) { janela = it }
    val dias = janela.substringBefore(" ").toInt()
    val r = Panorama.gerar(c, LocalDate.now(), dias)
    Caixa {
        Titulo(r.feitas().toString() + " de " + r.previstas() + " concluídos")
        Nota((r.segundos() / 60).toString() + " min em foco")
        Link("Revisar planejamento") { ir("Meu dia mudou") }
    }
    var detalhes by flag()
    Chave("Detalhar e exportar", detalhes) { detalhes = it }
    if (detalhes) {
        Text(r.texto())
        Nota("Apenas registros locais. As notas privadas ficam fora do resumo.")
        Row {
            Link("PDF") {
                arquivo = "PDF"
                conteudo = r.texto()
                gravar.launch("Panorama.pdf")
            }
            Link("CSV") {
                arquivo = "CSV"
                conteudo = r.texto().replace(" · ", ";")
                gravar.launch("Panorama.csv")
            }
        }
        val periodo =
            registros.filter {
                LocalDate.parse(it.dia()).isAfter(LocalDate.now().minusDays(dias.toLong()))
            }
        val noites = periodo.filter { it.tipo() == "Diário" && it.valor() >= 0 }
        if (noites.isNotEmpty())
            Nota(
                "Sono médio informado · " +
                    noites.map { it.valor() }.average().toInt() +
                    " min em " +
                    noites.size +
                    " registros"
            )
        a.todos()
            .filter { it.minutos() > 0 }
            .forEach { t ->
                val total = Panorama.segundosPorTarefa(c, t.titulo(), LocalDate.now(), dias)
                if (total > 0)
                    Nota(
                        t.titulo() +
                            " · Estimativa de " +
                            t.minutos() +
                            " min por bloco · " +
                            total / 60 +
                            " min registrados no período para esse título"
                    )
            }
        periodo
            .filter { it.tipo() == "Saída" || it.tipo() == "Foco" }
            .take(20)
            .forEach {
                Nota(
                    it.dia() +
                        " · " +
                        it.detalhe() +
                        " · " +
                        if (it.tipo() == "Saída") dinheiro(it.valor()) else tempo(it.valor())
                )
            }
    }
    Linha("Diário", "Sono, humor e energia") { ir("Diário") }
    Linha("Observações", "Escolha o que levar para a consulta") { ir("Observações") }
}
