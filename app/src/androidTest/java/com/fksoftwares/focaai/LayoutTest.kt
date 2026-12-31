package com.fksoftwares.focaai

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.fksoftwares.focaai.adapter.`in`.ui.Estrutura
import com.fksoftwares.focaai.adapter.`in`.ui.Lugar
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.LocalDemonstracao
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.configuration.CasosDeUso
import com.fksoftwares.focaai.configuration.Demonstracao
import com.fksoftwares.focaai.domain.foco.Alvo
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.preferencia.Preferencias
import com.fksoftwares.focaai.domain.rotina.Gatilho
import com.fksoftwares.focaai.domain.rotina.PlanoDeRotina
import com.fksoftwares.focaai.domain.saida.Orcamento
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.ModoDeAviso
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Abre todas as telas com dados de exemplo e procura texto cortado e botão pequeno. */
class LayoutTest {
    @get:Rule val tela = createComposeRule()

    private val hoje = LocalDate.now()
    private var rota by mutableStateOf("hoje")
    private var letra by mutableStateOf(1f)
    private var tema by mutableStateOf(Preferencias.Tema.CLARO)

    private fun exemplo(): CasosDeUso {
        val casos = Demonstracao.montar(hoje)
        casos.rotinas.salvar(
            null,
            PlanoDeRotina(
                Titulo("Sair de casa"),
                hoje,
                Recorrencia.diasUteis(),
                Gatilho.`as`(LocalTime.of(7, 30)),
                15,
                listOf("Chaves", "Carteira"),
                ModoDeAviso.NOTIFICACAO,
            ),
        )
        casos.alarmes.salvar(null, Titulo("Levantar"), LocalTime.of(6, 45), Recorrencia.diasUteis())
        casos.compras.incluir(Titulo("Café"))
        casos.desejos.guardar(Titulo("Pedal de guitarra"), Dinheiro.reais(850), 48)
        casos.foco.anotar("Comprar cordas")
        return casos
    }

    private fun abrir(casos: CasosDeUso) {
        val ambiente = Ambiente(casos, Runnable::run, Runnable::run)
        tela.setContent {
            val densidade = LocalDensity.current.density
            CompositionLocalProvider(
                LocalDensity provides Density(densidade, letra),
                LocalDemonstracao provides true,
            ) {
                TemaFoca(Preferencias.iniciais().comTema(tema)) {
                    key(rota) { Estrutura(ambiente, Navegador(listOf(Lugar(0, rota)))) }
                }
            }
        }
    }

    private fun rotas(casos: CasosDeUso): Map<String, String> {
        val tarefa = casos.tarefas.listar().first().id()
        val rotina = casos.rotinas.listar().first().id()
        return linkedMapOf(
            "hoje" to "hoje",
            "agenda" to "agenda",
            "listas" to "listas",
            "listas-rotinas" to "listas/rotinas",
            "listas-alarmes" to "listas/alarmes",
            "listas-compras" to "listas/compras",
            "foco-preparar" to "foco",
            "historico" to "historico",
            "tarefa" to "tarefa/$tarefa",
            "tarefa-form" to "tarefa-form",
            "tarefa-editar" to "tarefa-form/$tarefa",
            "rotina" to "rotina/$rotina/$hoje",
            "rotina-form" to "rotina-form/$rotina",
            "compromisso-form" to "compromisso-form",
            "alarme-form" to "alarme-form",
            "compra-form" to "compra-form",
            "rua-combinar" to "rua",
            "minuto" to "minuto",
            "travado" to "travado/$tarefa",
            "reorganizar" to "reorganizar",
            "diario" to "diario",
            "ajustes" to "ajustes",
            "copia" to "copia",
        )
    }

    private fun percorrer(escala: Float, sufixo: String) {
        val casos = exemplo()
        letra = escala
        abrir(casos)
        val defeitos = mutableListOf<String>()
        fun conferir(nome: String, destino: String) {
            rota = destino
            tela.waitForIdle()
            if (escala <= 1f) fotografar("$nome$sufixo")
            defeitos += tela.defeitosDeLayout().map { "$nome: $it" }
        }
        rotas(casos).forEach { (nome, destino) -> conferir(nome, destino) }
        casos.foco.iniciar(Titulo("Revisar proposta"), Alvo.livre(), MetodoDeFoco.POMODORO)
        casos.saidas.iniciar(
            Orcamento(Dinheiro.reais(200), Dinheiro.reais(50)),
            LocalTime.of(1, 0),
            "Voltar cedo",
            45,
        )
        conferir("foco", "foco/agora")
        conferir("rua", "rua/agora")
        assertEquals("", defeitos.distinct().joinToString("\n"))
    }

    @Test fun letraNormalNoTemaClaro() = percorrer(1f, "")

    @Test
    fun letraNormalNoTemaEscuro() {
        tema = Preferencias.Tema.ESCURO
        percorrer(1f, "-escuro")
    }

    @Test
    fun todasAsTelasAbremComLetraDobrada() {
        val casos = exemplo()
        letra = 2f
        abrir(casos)
        rotas(casos).forEach { (nome, destino) ->
            rota = destino
            tela.waitForIdle()
            if (nome in setOf("hoje", "foco-preparar", "historico")) fotografar("$nome-letra-dobrada")
        }
    }
}
