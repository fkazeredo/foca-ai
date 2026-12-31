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
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import com.fksoftwares.focaai.domain.item.Detalhes
import com.fksoftwares.focaai.domain.item.Grupo
import com.fksoftwares.focaai.domain.item.PlanoDeItem
import com.fksoftwares.focaai.domain.item.Quando
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.preferencia.Preferencias
import com.fksoftwares.focaai.domain.saida.Orcamento
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val CAPITULOS_DO_MANUAL = 14

/** Abre todas as telas com dados de exemplo e procura texto cortado e botão pequeno. */
class LayoutTest {
    @get:Rule val tela = createComposeRule()

    private val hoje = LocalDate.now()
    private var rota by mutableStateOf("hoje")
    private var letra by mutableStateOf(1f)
    private var tema by mutableStateOf(Preferencias.Tema.CLARO)

    private fun exemplo(): CasosDeUso {
        val casos = Demonstracao.montar(hoje)
        fun guardar(plano: PlanoDeItem) = casos.itens.salvar(null, plano)
        fun plano(tipo: TipoDeItem, titulo: String) = PlanoDeItem.de(tipo, Titulo(titulo))
        guardar(plano(TipoDeItem.REMEDIO, "Vitamina").quando(Quando.em(hoje, LocalTime.of(20, 0))))
        guardar(
            plano(TipoDeItem.CONTA, "Internet")
                .quando(Quando.em(hoje, LocalTime.of(9, 0)).repetindo(Recorrencia.mensal()))
                .com(Detalhes.nenhum().custando(Dinheiro.reais(120)))
        )
        guardar(plano(TipoDeItem.LISTA, "Mercado").comEtapas(listOf("Café", "Pão")))
        guardar(plano(TipoDeItem.LEMBRETE, "Mandar foto").quando(Quando.noDia(hoje)))
        casos.decisoes.guardar(Titulo("Pedal de guitarra"), Dinheiro.reais(850), 48)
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
        val itens = casos.itens.listar()
        val tarefa = itens.first { it.tipo() == TipoDeItem.TAREFA }.id()
        val rotina = casos.rotinas.listar().first().id()
        val telas =
            linkedMapOf(
                "hoje" to "hoje",
                "agenda" to "agenda",
                "agenda-passado" to "agenda/passado",
                "rotinas" to "rotinas",
                "rotina-form" to "rotina-form/$rotina",
                "rotina-nova" to "rotina-form",
                "foco-vazio" to "foco",
                "anotar" to "anotar",
                "anotar-editar" to "anotar/editar/$tarefa",
                "comecar" to "comecar/$tarefa/$hoje",
                "rua-combinar" to "rua",
                "minuto" to "minuto",
                "travado" to "travado/$tarefa/$hoje",
                "retomar" to "retomar",
                "reorganizar" to "reorganizar",
                "diario" to "diario",
                "ajustes" to "ajustes",
                "copia" to "copia",
                "manual" to "manual",
            )
        repeat(CAPITULOS_DO_MANUAL) { telas["manual-$it"] = "manual/$it" }
        Grupo.entries.forEach { telas["tudo-$it"] = "tudo/$it" }
        TipoDeItem.entries.forEach { telas["anotar-$it"] = "anotar/tipo/$it" }
        itens.forEach { telas["item-${it.tipo()}"] = "item/${it.id()}/$hoje" }
        return telas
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
        val tarefa = casos.itens.listar().first { it.tipo() == TipoDeItem.TAREFA }
        casos.foco.iniciar(
            Titulo(tarefa.titulo()),
            Alvo.item(tarefa.id(), hoje),
            MetodoDeFoco.POMODORO,
        )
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
            if (nome in setOf("hoje", "anotar-TAREFA", "agenda-passado")) fotografar("$nome-letra-dobrada")
        }
    }
}
