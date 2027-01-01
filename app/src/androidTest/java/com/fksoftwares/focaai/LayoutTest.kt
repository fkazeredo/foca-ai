package com.fksoftwares.focaai

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.fksoftwares.focaai.adapter.`in`.ui.Estrutura
import com.fksoftwares.focaai.adapter.`in`.ui.Lugar
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.LocalDemonstracao
import com.fksoftwares.focaai.adapter.`in`.ui.tela.Assunto
import com.fksoftwares.focaai.adapter.`in`.ui.tela.FreioTela
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.EscolhasDoDia
import com.fksoftwares.focaai.configuration.CasosDeUso
import com.fksoftwares.focaai.configuration.Demonstracao
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.decisao.Alternativa
import com.fksoftwares.focaai.domain.decisao.Caminho
import com.fksoftwares.focaai.domain.decisao.Dilema
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar
import com.fksoftwares.focaai.domain.decisao.Reflexao
import com.fksoftwares.focaai.domain.foco.Alvo
import com.fksoftwares.focaai.domain.item.Detalhes
import com.fksoftwares.focaai.domain.item.Dose
import com.fksoftwares.focaai.domain.item.Grupo
import com.fksoftwares.focaai.domain.item.PlanoDeItem
import com.fksoftwares.focaai.domain.item.Porcao
import com.fksoftwares.focaai.domain.item.Quando
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.preferencia.Preferencias
import com.fksoftwares.focaai.domain.regra.Momento
import com.fksoftwares.focaai.domain.regra.Termos
import com.fksoftwares.focaai.domain.saida.Orcamento
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Feriado
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val CAPITULOS_DO_MANUAL = 19

/** Abre todas as telas com dados de exemplo e procura texto cortado e botão pequeno. */
class LayoutTest {
    @get:Rule val tela = createComposeRule()

    private val hoje = LocalDate.now()
    private lateinit var ambiente: Ambiente
    private var rota by mutableStateOf("hoje")
    private var letra by mutableStateOf(1f)
    private var tema by mutableStateOf(Preferencias.Tema.CLARO)

    private fun exemplo(): CasosDeUso {
        val casos = Demonstracao.montar(
            hoje,
            FocaAiApplication.idioma(ApplicationProvider.getApplicationContext()),
        )
        fun guardar(plano: PlanoDeItem) = casos.itens.salvar(null, plano)
        fun plano(tipo: TipoDeItem, titulo: String) = PlanoDeItem.de(tipo, Titulo(titulo))
        val mg = listOf(BigDecimal("75"), BigDecimal("37.5"))
        guardar(
            plano(TipoDeItem.REMEDIO, "Vitamina")
                .quando(Quando.em(hoje, LocalTime.of(20, 0)).repetindo(Recorrencia.diaria()))
                .com(Detalhes.nenhum().tomando(Dose.de(mg.map { Porcao(it, 2) })))
        )
        casos.estoque.contar("Vitamina", mg.associateWith { 9 })
        guardar(
            plano(TipoDeItem.COMPROMISSO, "Dentista")
                .quando(Quando.em(hoje.plusDays(1), LocalTime.of(14, 0)))
                .com(Detalhes.nenhum().durando(60).saindo(10, 30))
        )
        guardar(
            plano(TipoDeItem.COMPROMISSO, "Visita de Caio")
                .quando(Quando.em(hoje.plusDays(1), LocalTime.of(13, 0)))
                .com(Detalhes.nenhum().durando(45))
        )
        guardar(
            plano(TipoDeItem.CONTA, "Internet")
                .quando(Quando.em(hoje, LocalTime.of(9, 0)).repetindo(Recorrencia.mensal()))
                .com(Detalhes.nenhum().custando(Dinheiro.reais(120)))
        )
        guardar(plano(TipoDeItem.LISTA, "Mercado").comEtapas(listOf("Café", "Pão")))
        guardar(plano(TipoDeItem.LEMBRETE, "Mandar foto").quando(Quando.noDia(hoje)))
        guardar(
            plano(TipoDeItem.DESEJO, "Pedal de guitarra")
                .quando(Quando.em(hoje.plusDays(2), LocalTime.of(19, 0)))
                .com(Detalhes.nenhum().custando(Dinheiro.reais(850)))
        )
        casos.regras.salvar(
            null,
            Termos.de(Momento.DORMIR, "Apago a luz").depoisDas(LocalTime.of(23, 0)),
        )
        casos.decisoes.esperar(null, compra("Fone"), 24 * 60, PlanoSeVoltar.SAIR_DE_PERTO)
        casos.decisoes.fazer(null, compra("Relógio"), "Quero para a viagem")
        casos.foco.anotar("Comprar cordas")
        val tarefa = casos.itens.listar().first { it.tipo() == TipoDeItem.TAREFA }
        casos.foco.iniciar(
            Titulo(tarefa.titulo()),
            Alvo.item(tarefa.id(), hoje),
            MetodoDeFoco.INICIO_CURTO,
        )
        casos.foco.encerrar("Falta conferir a seção 3")
        casos.dia.salvar(
            hoje.plusDays(1),
            EscolhasDoDia(
                Feriado.chamado(hoje.plusDays(1), "Aniversário da cidade"),
                setOf(),
                setOf(),
                mapOf(),
                mapOf(),
            ),
        )
        return casos
    }

    private fun compra(nome: String) =
        Reflexao.reconstituir(
            Dilema(Caminho.COMPRAR, Titulo(nome), Dinheiro.reais(850), ""),
            listOf(
                Alternativa.BEM,
                Alternativa.DESCOBRI_HOJE,
                Alternativa.TENHO_E_FUNCIONA,
                Alternativa.ESPERAR_NAO_MUDA,
                Alternativa.PARCELADO,
                Alternativa.TRANQUILO,
            ),
        )

    private fun abrir(casos: CasosDeUso) {
        ambiente = Ambiente(casos, Runnable::run, Runnable::run)
        tela.setContent {
            val densidade = LocalDensity.current.density
            CompositionLocalProvider(
                LocalDensity provides Density(densidade, letra),
                LocalDemonstracao provides true,
            ) {
                TemaFoca(Preferencias.iniciais().comTema(tema)) {
                    key(rota) {
                        val navegador = Navegador(listOf(Lugar(0, rota)))
                        Estrutura(ambiente, navegador)
                        FreioTela(ambiente, navegador)
                    }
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
                "rotina-duplicada" to "rotina-form/$rotina/duplicar",
                "foco-vazio" to "foco",
                "anotar" to "anotar",
                "anotar-editar" to "anotar/editar/$tarefa",
                "comecar" to "comecar/$tarefa/$hoje",
                "rua-combinar" to "rua",
                "apoio" to "apoio",
                "calma" to "calma",
                "decisoes" to "decisoes",
                "regras" to "regras",
                "regra" to "regra/${casos.regras.regras().first().id()}",
                "regra-nova" to "regra",
                "calma-de-fora" to "calma/nova/COMPRAR/Fone",
                "escolher" to "escolher",
                "retomar" to "retomar",
                "parar" to "parar",
                "descansar" to "descansar",
                "ajuda" to "ajuda/$tarefa/$hoje",
                "reorganizar" to "reorganizar",
                "reorganizar-amanha" to "reorganizar/${hoje.plusDays(1)}",
                "relatorios" to "relatorios",
                "relatorio-exportar" to "relatorio-exportar/SEMANA/$hoje",
                "relatorio-exportar-ano" to "relatorio-exportar/ANO/$hoje",
                "anotar-em-um-dia" to "anotar/dia/${hoje.plusDays(1)}",
                "feriado" to "feriado/$hoje",
                "feriado-marcado" to "feriado/${hoje.plusDays(1)}",
                "sobreposicoes" to "sobreposicoes",
                "sobreposicoes-nenhuma" to "sobreposicoes/${hoje.plusDays(90)}",
                "diario" to "diario",
                "ajustes" to "ajustes",
                "copia" to "copia",
                "manual" to "manual",
            )
        Assunto.entries.forEach { telas["ajustes-$it"] = "ajustes/$it" }
        repeat(CAPITULOS_DO_MANUAL) { telas["manual-$it"] = "manual/$it" }
        Grupo.entries.forEach { telas["tudo-$it"] = "tudo/$it" }
        TipoDeItem.entries.forEach { telas["anotar-$it"] = "anotar/tipo/$it" }
        casos.decisoes.decisoes().forEach {
            val decisao = it.decisao()
            telas["decisao-${decisao.escolha()}"] = "decisao/${decisao.id()}"
        }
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
        tela.runOnUiThread { frear() }
        conferir("freio", "hoje/freio")
        assertEquals("", defeitos.distinct().joinToString("\n"))
    }

    private fun frear() =
        ambiente.freio.antes(
            Momento.COMPRAR,
            { it.custando(Dinheiro.reais(850)) },
            null,
        ) {}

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
