package com.fksoftwares.focaai

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.view.WindowInsets
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.fksoftwares.focaai.adapter.`in`.ui.MainActivity
import com.fksoftwares.focaai.adapter.`in`.ui.tour.Passos
import com.fksoftwares.focaai.adapter.out.aviso.NotificadorAndroidAdapter
import com.fksoftwares.focaai.adapter.out.persistencia.Banco
import com.fksoftwares.focaai.adapter.shared.AvisoIntent
import com.fksoftwares.focaai.application.port.`in`.Guardados
import com.fksoftwares.focaai.application.port.`in`.ItemDaRotina
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.aviso.Aviso
import com.fksoftwares.focaai.domain.aviso.Intensidade
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso
import com.fksoftwares.focaai.domain.decisao.Caminho
import com.fksoftwares.focaai.domain.decisao.Dilema
import com.fksoftwares.focaai.domain.decisao.Fase
import com.fksoftwares.focaai.domain.decisao.Reflexao
import com.fksoftwares.focaai.domain.historico.Periodo
import com.fksoftwares.focaai.domain.item.Acao
import com.fksoftwares.focaai.domain.item.Antecedencia
import com.fksoftwares.focaai.domain.item.Detalhes
import com.fksoftwares.focaai.domain.item.Item
import com.fksoftwares.focaai.domain.item.Passo
import com.fksoftwares.focaai.domain.item.PlanoDeItem
import com.fksoftwares.focaai.domain.item.Quando
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.regra.Momento
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** O aplicativo real, com banco e avisos do Android. */
class FluxoTest {
    @get:Rule(order = 0)
    val permissao: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 1) val app = createAndroidComposeRule<MainActivity>()

    /** Entre uma tela e outra pode não haver nada para consultar, e isso também é esperar. */
    private fun esperar(texto: String) =
        try {
            app.waitUntil(20_000) {
                app.onAllNodesWithText(texto)
                    .fetchSemanticsNodes(atLeastOneRootRequired = false)
                    .isNotEmpty()
            }
        } catch (demorou: ComposeTimeoutException) {
            throw AssertionError("Não apareceu: $texto. Na tela: ${textosNaTela()}", demorou)
        }

    private fun textosNaTela() =
        app.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
            .flatMap { it.config[SemanticsProperties.Text] }
            .joinToString(" | ")

    /** O rodapé anda enquanto o teclado entra ou sai, e um toque nessa hora se perde. */
    private fun fecharTeclado() {
        val janela = app.activity.window
        app.runOnUiThread { janela.insetsController?.hide(WindowInsets.Type.ime()) }
        app.waitUntil(20_000) {
            janela.decorView.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) != true
        }
        app.waitForIdle()
    }

    /** O nome aparece no menu e, só depois de ler o dia, também no título. */
    private fun hojeAberto() =
        app.onAllNodesWithText("Hoje")
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
            .size > 1

    private fun esperarHoje() {
        app.waitUntil(20_000) { hojeAberto() }
        app.waitForIdle()
    }

    private fun comecar() {
        val demonstracao = app.onAllNodesWithText("Sair")
        fun naDemonstracao() =
            demonstracao.fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        app.waitUntil(20_000) { naDemonstracao() || hojeAberto() }
        if (naDemonstracao()) demonstracao.onFirst().performClick()
        esperarHoje()
    }

    private fun abrirAjustes(assunto: String) {
        app.onNodeWithContentDescription("Ajustes").performClick()
        tocar(assunto)
    }

    /** O que está mais abaixo em uma aba só existe depois de rolar até ele. */
    private fun tocarEmApoio(texto: String) {
        app.onNodeWithText("Apoio").performClick()
        esperar("O que você precisa agora?")
        app.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(texto))
        app.onNodeWithText(texto).performClick()
    }

    private fun tocar(texto: String) {
        esperar(texto)
        app.onNodeWithText(texto).performScrollTo().performClick()
    }

    /** Com letra grande, a barra desliza. */
    private fun abrirAba(nome: String) =
        app.onNodeWithText(nome).performScrollTo().performClick()

    private fun semDefeitos() {
        app.waitForIdle()
        assertEquals("", app.defeitosDeLayout().distinct().joinToString("\n"))
    }

    /** O banco é um só: o que um teste anota não pode ocupar a tela do seguinte. */
    @After
    fun limpar() {
        casos().itens.listar().forEach { casos().itens.excluir(it.id()) }
        casos().decisoes.decisoes().forEach { casos().decisoes.excluir(it.decisao().id()) }
        casos().foco.distracoes().forEach { casos().foco.descartarDistracao(it.id()) }
        casos().silencio.desligar()
    }

    private fun casos() = FocaAiApplication.de(app.activity).casos()

    /** Um lembrete de hoje, criado direto nos casos de uso, e o aviso que ele geraria. */
    private fun lembrete(passo: Passo, intensidade: Intensidade): Aviso {
        val hoje = LocalDate.now()
        val id =
            casos()
                .itens
                .salvar(
                    null,
                    PlanoDeItem.de(TipoDeItem.LEMBRETE, Titulo("Regar as plantas"))
                        .quando(Quando.noDia(hoje)),
                )
        return Aviso(
            TipoDeAviso.ITEM,
            id,
            hoje,
            passo,
            "Regar as plantas",
            LocalDateTime.now(),
            intensidade,
        )
    }

    private fun mostrar(aviso: Aviso) =
        NotificadorAndroidAdapter(app.activity) { "" }
            .mostrar(aviso, casos().responderAvisos.conversar(aviso).get())

    private fun diaDe(item: Item) = item.plano().quando().dia().get()

    private fun aberto(aviso: Aviso) =
        casos().itens.buscar(aviso.item().get()).filter { it.aberto(aviso.dia().get()) }.isPresent

    private fun botao(nome: String): Notification.Action? =
        app.activity
            .getSystemService(NotificationManager::class.java)
            .activeNotifications
            .flatMap { it.notification.actions?.toList().orEmpty() }
            .firstOrNull { it.title == nome }

    @Test
    fun anotarFazerEEncontrarNoQueJaFoi() {
        comecar()
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        fotografar("fluxo-anotar")
        app.onNodeWithText("Escreva em uma frase").performTextInput("Separar material")
        esperar("Descrição (opcional)")
        app.onNodeWithText("Descrição (opcional)").performTextInput("Pegar a pasta azul")
        app.onNodeWithText("Quando").performScrollTo().performClick()
        esperar("Dia e hora")
        fotografar("fluxo-quando")
        app.onNodeWithText("Dia e hora").performClick()
        esperar("Hora")
        app.onNodeWithText("Hora").performScrollTo().performClick()
        esperar("Pronto")
        fotografar("fluxo-relogio")
        app.onNodeWithText("Cancelar").performClick()
        app.onNodeWithText("Dia").performScrollTo().performClick()
        esperar("Pronto")
        fotografar("fluxo-calendario")
        app.onNodeWithText("Cancelar").performClick()
        app.onNodeWithText("Quando").performScrollTo().performClick()
        esperar("Hoje, sem hora")
        app.onNodeWithText("Hoje, sem hora").performClick()
        fecharTeclado()
        app.onNodeWithText("Salvar").performClick()
        esperar("Já fiz")
        app.onAllNodesWithText("Separar material").onFirst().assertExists()
        app.onNodeWithText("Pegar a pasta azul").assertExists()
        app.onNodeWithText("Já fiz").performClick()
        esperar("Desfazer")
        app.onNodeWithText("Agenda").performClick()
        esperar("Histórico")
        app.onNodeWithText("Histórico").performClick()
        esperar("Tempo em foco")
        app.waitForIdle()
        app.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Separar material"))
        app.onAllNodesWithText("Separar material").onFirst().assertExists()
        fotografar("fluxo-ja-foi")
    }

    @Test
    fun aAjudaAbreEFechaQuandoAPessoaQuer() {
        comecar()
        abrirAjustes("Ajuda")
        esperar("Demonstração")
        app.onNodeWithText("Demonstração").performClick()
        esperar("Passo 1 de ${Passos.size}")
        app.onNodeWithText("Avançar").performClick()
        esperar("Passo 2 de ${Passos.size}")
        app.onNodeWithText("Sair").performClick()
        esperar("Manual")
        app.onNodeWithText("Manual").performClick()
        esperar("Onde está cada coisa")
        fotografar("fluxo-manual")
        app.onNodeWithText("Onde está cada coisa").performClick()
        esperar("Próximo: Anotar")
        app.onNodeWithText("Próximo: Anotar").performScrollTo().performClick()
        esperar("Próximo: Os tipos")
        app.onNodeWithContentDescription("Voltar").performClick()
        esperar("Onde está cada coisa")
        app.onNodeWithContentDescription("Voltar").performClick()
        esperar("Demonstração")
    }

    /** O botão muda de nome quando já existe alguma. */
    private fun abrirRotinaNova() {
        app.onNodeWithText("Rotinas").performClick()
        val botao = hasText("Criar rotina") or hasText("Nova rotina")
        app.waitUntil(20_000) {
            app.onAllNodes(botao).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
        app.onNode(botao).performScrollTo().performClick()
    }

    @Test
    fun aRotinaJaNasceComOsItens() {
        comecar()
        abrirRotinaNova()
        esperar("Nome da rotina")
        app.onNodeWithText("Nome da rotina").performTextInput("Trabalho")
        fecharTeclado()
        tocar("Dias")
        esperar("Segunda a sexta")
        app.onNodeWithText("Segunda a sexta").performClick()
        app.onNodeWithText("Adicionar item e hora")
            .performScrollTo()
            .performTextInput("Almoço às 12h")
        app.onNodeWithContentDescription("Adicionar").performClick()
        esperar("12:00")
        fotografar("fluxo-rotina-com-item")
        app.onNodeWithText("Adicionar item e hora").performTextInput("Reunião da equipe")
        app.onNodeWithContentDescription("Adicionar").performClick()
        esperar("O que acontece nesse horário?")
        fotografar("fluxo-rotina-item")
        app.onNodeWithContentDescription("Voltar").performClick()
        esperar("Escolha a hora de Reunião da equipe para salvar.")
        app.onNodeWithText("Salvar rotina").assertIsNotEnabled()
        app.onNodeWithContentDescription("Tirar Reunião da equipe")
            .performScrollTo()
            .performClick()
        fecharTeclado()
        app.onNodeWithText("Salvar rotina").performClick()
        esperar("Segunda a sexta, 1 item")
        app.onNodeWithText("Almoço").assertDoesNotExist()
        semDefeitos()
        fotografar("fluxo-rotinas-fechadas")
        tocar("Trabalho")
        esperar("Editar rotina")
        fotografar("fluxo-rotina-aberta")
        app.onNodeWithText("Almoço").assertExists()
        duplicarParaSexta()
    }

    @Test
    fun aSugestaoDeAcademiaJaVemComDuracao() {
        comecar()
        abrirRotinaNova()
        tocar("Academia")
        esperar("O que acontece nesse horário?")
        app.onNodeWithText("Duração").performScrollTo().assertExists()
        app.onNodeWithText("1h").assertExists()
        fotografar("fluxo-rotina-academia")
        app.onNodeWithText("Salvar").performClick()
        esperar("Academia, 1h")
        semDefeitos()
    }

    @Test
    fun aContaTemAlarmeComDiasEHoraQueAPessoaEscolhe() {
        comecar()
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        app.onNodeWithText("Escreva em uma frase").performTextInput("Pagar internet")
        fecharTeclado()
        esperar("Avisar às")
        app.onNodeWithText("Avisar às").performScrollTo().assertExists()
        app.onNodeWithText("Alarme antes").performScrollTo().performClick()
        esperar("2 dias")
        app.onNodeWithText("2 dias").performClick()
        fotografar("fluxo-quanto-antes")
        app.onNodeWithText("Pronto").performClick()
        semDefeitos()
        fotografar("fluxo-conta-com-alarme")
        app.onNodeWithText("Salvar").performClick()
        app.waitUntil(20_000) { casos().itens.listar().any { it.titulo() == "Pagar internet" } }
        val conta = casos().itens.listar().single { it.titulo() == "Pagar internet" }
        assertEquals(Antecedencia.emDias(1, 2), conta.plano().antecedencia())
    }

    @Test
    fun puxarHojeMostraOQueMudouPorFora() {
        comecar()
        casos()
            .itens
            .salvar(
                null,
                PlanoDeItem.de(TipoDeItem.TAREFA, Titulo("Separar as notas"))
                    .quando(Quando.noDia(LocalDate.now())),
            )
        app.onAllNodes(hasScrollToNodeAction()).onFirst().performTouchInput { swipeDown() }
        esperar("Separar as notas")
    }

    @Test
    fun marcarFeriadoPerguntaSeODiaMuda() {
        comecar()
        val hoje = LocalDate.now()
        val expediente =
            casos()
                .rotinas
                .salvar(null, Titulo("Expediente"), Recorrencia.diaria(), listOf())
        app.onNodeWithText("Agenda").performClick()
        esperar("Marcar como feriado")
        app.onNodeWithText("Marcar como feriado").performClick()
        esperar("Qual feriado ou folga?")
        app.onNodeWithText("Qual feriado ou folga?").performTextInput("Ano Novo")
        fecharTeclado()
        tocar("Sim")
        escolherRotina("Expediente")
        semDefeitos()
        fotografar("fluxo-feriado")
        app.onNodeWithText("Marcar como feriado").performClick()
        esperar("Feriado. Toque para mudar ou desmarcar.")
        assertEquals(
            "Ano Novo",
            casos().agenda.consultar(Periodo.dia(hoje)).single().feriado().get().nome(),
        )
        assertFalse(casos().rotinas.buscar(expediente).get().vale(hoje))
        abrirAba("Hoje")
        esperar("Ano Novo")
        semDefeitos()
        fotografar("fluxo-hoje-feriado")
        app.onNodeWithText("Ano Novo").performClick()
        tocar("Desmarcar feriado")
        app.waitUntil(20_000) {
            casos().agenda.consultar(Periodo.dia(hoje)).single().feriado().isEmpty
        }
        assertTrue(casos().rotinas.buscar(expediente).get().vale(hoje))
        casos().rotinas.excluir(expediente)
    }

    @Test
    fun rotinaSemDiasFicaGuardadaParaQuandoPrecisar() {
        comecar()
        val dia = LocalDate.now().plusDays(6)
        abrirRotinaNova()
        esperar("Nome da rotina")
        app.onNodeWithText("Nome da rotina").performTextInput("Descanso")
        app.onNodeWithText("Adicionar item e hora")
            .performScrollTo()
            .performTextInput("Regar as plantas às 9h")
        app.onNodeWithContentDescription("Adicionar").performClick()
        esperar("09:00")
        fecharTeclado()
        semDefeitos()
        fotografar("fluxo-rotina-sem-dias")
        app.onNodeWithText("Salvar rotina").performClick()
        esperar("Sem dias, 1 item")
        fun descanso() = casos().rotinas.listar().single { it.nome().texto() == "Descanso" }
        assertFalse(descanso().dias().repete())
        abrirPorFora("reorganizar/$dia")
        escolherRotina("Descanso")
        esperar("Regar as plantas")
        semDefeitos()
        fotografar("fluxo-reorganizar-com-rotina")
        app.onNodeWithText("Salvar").performClick()
        app.waitUntil(20_000) { descanso().vale(dia) }
        assertFalse(descanso().vale(dia.plusDays(1)))
        casos().rotinas.excluir(descanso().id())
    }

    @Test
    fun oRemedioMarcadoNoApoioApareceEmHojeAteComprar() {
        comecar()
        casos()
            .itens
            .salvar(
                null,
                PlanoDeItem.de(TipoDeItem.REMEDIO, Titulo("Vitamina"))
                    .quando(Quando.em(LocalDate.now(), LocalTime.of(23, 0))),
            )
        tocarEmApoio("Comprar remédio")
        esperar("Qual está faltando?")
        tocar("Vitamina")
        esperar("Falta comprar")
        app.onNodeWithText("Outro remédio").performTextInput("Pomada")
        app.onNodeWithContentDescription("Adicionar").performClick()
        esperar("Pomada")
        fecharTeclado()
        semDefeitos()
        fotografar("fluxo-comprar-remedio")
        app.onNodeWithContentDescription("Excluir Vitamina").performClick()
        esperar("Vitamina saiu das compras")
        assertEquals(listOf("Pomada"), casos().hoje.consultar().remediosEmFalta())
        app.onNodeWithText("Desfazer").performClick()
        app.waitUntil(20_000) { casos().hoje.consultar().remediosEmFalta().size == 2 }
        abrirPorFora("hoje")
        app.waitUntil(20_000) {
            app.onAllNodesWithText("Comprei mais")
                .fetchSemanticsNodes(atLeastOneRootRequired = false)
                .size == 2
        }
        semDefeitos()
        fotografar("fluxo-comprar-remedio-em-hoje")
        // A pomada não tem horário: fica acima do que fazer agora. A vitamina, na hora dela.
        app.onAllNodesWithText("Comprei mais").onFirst().performClick()
        esperar("Comprado: Pomada")
        assertEquals(listOf("Vitamina"), casos().hoje.consultar().remediosEmFalta())
        casos().remedios.desmarcar("Vitamina")
    }

    @Test
    fun itensNaMesmaHoraAvisamAteAPessoaResolver() {
        comecar()
        val dia = LocalDate.now().plusDays(2)
        fun compromisso(titulo: String, hora: LocalTime) =
            casos()
                .itens
                .salvar(
                    null,
                    PlanoDeItem.de(TipoDeItem.COMPROMISSO, Titulo(titulo))
                        .quando(Quando.em(dia, hora))
                        .com(Detalhes.nenhum().durando(60)),
                )
        compromisso("Dentista", LocalTime.of(15, 0))
        compromisso("Aula", LocalTime.of(15, 30))
        abrirPorFora("sobreposicoes")
        esperar("30 min ao mesmo tempo.")
        semDefeitos()
        fotografar("fluxo-sobreposicoes")
        tocar("Está certo assim")
        esperar("Tudo certo")
        assertTrue(casos().sobreposicoes.proximas().isEmpty())
    }

    @Test
    fun juntarOsAvisosResolveOConflitoEViajaNaNotificacao() {
        comecar()
        val dia = LocalDate.now().plusDays(2)
        fun anotar(tipo: TipoDeItem, titulo: String) =
            casos()
                .itens
                .salvar(
                    null,
                    PlanoDeItem.de(tipo, Titulo(titulo))
                        .quando(Quando.em(dia, LocalTime.of(12, 0)))
                        .com(Detalhes.nenhum().durando(60)),
                )
        val almoco = anotar(TipoDeItem.REFEICAO, "Almoço")
        val consulta = anotar(TipoDeItem.COMPROMISSO, "Consulta")
        abrirPorFora("sobreposicoes")
        esperar("Juntar os avisos")
        semDefeitos()
        fotografar("fluxo-juntar-avisos")
        tocar("Juntar os avisos")
        esperar("Tudo certo")
        fun aviso(id: Id, titulo: String) =
            Aviso(
                TipoDeAviso.ITEM,
                id,
                dia,
                Passo.ABERTURA,
                titulo,
                dia.atTime(12, 0),
                Intensidade.ALARME,
            )
        val junto = Aviso.juntar(listOf(aviso(almoco, "Almoço"), aviso(consulta, "Consulta")))
        val lido = AvisoIntent.ler(AvisoIntent.popUp(app.activity, junto))
        assertEquals(junto.chave(), lido.chave())
        assertEquals(2, lido.separados().size)
        assertTrue(casos().responderAvisos.conversar(lido).isPresent)
        abrirPorFora("item/$almoco/$dia")
        esperar("Avisa junto com Consulta, quando tocam na mesma hora.")
        semDefeitos()
        fotografar("fluxo-item-avisa-junto")
        tocar("Separar os avisos")
        app.waitUntil(20_000) { casos().sobreposicoes.avisamJuntoCom(almoco).isEmpty() }
    }

    @Test
    fun hojeDeslizaParaOntemEParaOsProximosDias() {
        comecar()
        val hoje = LocalDate.now()
        fun anotar(titulo: String, dia: LocalDate) =
            casos()
                .itens
                .salvar(
                    null,
                    PlanoDeItem.de(TipoDeItem.COMPROMISSO, Titulo(titulo))
                        .quando(Quando.em(dia, LocalTime.of(12, 0)))
                        .com(Detalhes.nenhum().durando(60)),
                )
        val reuniao = anotar("Reunião", hoje.minusDays(1))
        anotar("Ensaio", hoje.plusDays(1))
        fun deslizar(movimento: TouchInjectionScope.() -> Unit) =
            app.onAllNodes(hasScrollToNodeAction()).onFirst().performTouchInput(movimento)
        abrirPorFora("hoje")
        esperarHoje()
        deslizar { swipeLeft() }
        esperar("Amanhã")
        esperar("Ensaio")
        semDefeitos()
        fotografar("fluxo-hoje-amanha")
        deslizar { swipeRight() }
        esperarHoje()
        deslizar { swipeRight() }
        esperar("Ontem")
        app.onNodeWithContentDescription("Concluir Reunião").performClick()
        app.waitUntil(20_000) {
            casos().itens.buscar(reuniao).get().feito(hoje.minusDays(1))
        }
        semDefeitos()
        fotografar("fluxo-hoje-ontem")
        abrirAba("Hoje")
        esperarHoje()
    }

    /** Abre o campo Rotinas de um dia e marca ou desmarca uma delas. */
    private fun escolherRotina(nome: String) {
        tocar("Rotinas")
        esperar("Pronto")
        app.onAllNodesWithText(nome).onLast().performClick()
        app.onNodeWithText("Pronto").performClick()
    }

    /** Marca ou desmarca a caixa de um item. */
    private fun marcar(nome: String) =
        app.onNodeWithContentDescription(nome).performScrollTo().performClick()

    private fun abrirPorFora(rota: String) =
        app.runOnUiThread { app.activity.startActivity(AvisoIntent.abrir(app.activity, rota)) }

    @Test
    fun qualquerHoraPodeSerDeMadrugadaNoFimDoDia() {
        comecar()
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        app.onNodeWithText("Escreva em uma frase").performTextInput("Ligar para o Caio às 5h")
        fecharTeclado()
        tocar("De madrugada, no fim do dia")
        semDefeitos()
        fotografar("fluxo-madrugada")
        app.onNodeWithText("Salvar").performClick()
        fun anotado() = casos().itens.listar().filter { it.titulo().startsWith("Ligar") }
        app.waitUntil(20_000) { anotado().isNotEmpty() }
        val quando = anotado().single().plano().quando()
        assertTrue(quando.madrugada())
        val dia = quando.dia().get()
        assertEquals(dia.plusDays(1).atTime(5, 0), quando.momento(dia).get())
    }

    @Test
    fun reorganizarEscolheRotinasEItensDeQualquerDia() {
        comecar()
        val dia = LocalDate.now().plusDays(5)
        fun plano(titulo: String, hora: Int) =
            PlanoDeItem.de(TipoDeItem.LEMBRETE, Titulo(titulo))
                .quando(Quando.em(dia, LocalTime.of(hora, 0)))
        casos().itens.salvar(null, plano("Regar as plantas", 10))
        val viagem =
            casos()
                .rotinas
                .salvar(
                    null,
                    Titulo("Viagem"),
                    Recorrencia.nenhuma(),
                    listOf(ItemDaRotina(null, plano("Fazer a mala", 8))),
                )
        abrirPorFora("reorganizar/$dia")
        esperar("Itens do dia")
        marcar("Regar as plantas")
        escolherRotina("Viagem")
        esperar("Fazer a mala")
        app.onNodeWithText("Fazer a mala").performScrollTo().performClick()
        esperar("Hora só neste dia")
        semDefeitos()
        fotografar("fluxo-reorganizar-item")
        app.onNodeWithText("Pronto").performClick()
        semDefeitos()
        fotografar("fluxo-reorganizar")
        app.onNodeWithText("Salvar").performClick()
        fun noDia(data: LocalDate) =
            casos().agenda.consultar(Periodo.dia(data)).single().itens().map { it.titulo() }
        app.waitUntil(20_000) { noDia(dia) == listOf("Fazer a mala") }
        assertTrue(noDia(dia.plusDays(1)).isEmpty())
        casos().rotinas.excluir(viagem)
    }

    @Test
    fun oRelatorioMostraOFeitoEEscolheOQueExportar() {
        comecar()
        val hoje = LocalDate.now()
        val id =
            casos()
                .itens
                .salvar(
                    null,
                    PlanoDeItem.de(TipoDeItem.TAREFA, Titulo("Separar as notas"))
                        .quando(Quando.noDia(hoje)),
                )
        casos().itens.responder(id, hoje, Acao.FEITO)
        abrirAba("Relatórios")
        esperar("Planejado e feito")
        semDefeitos()
        fotografar("fluxo-relatorios")
        app.onNodeWithText("Exportar relatório").performClick()
        tocar("Saúde")
        esperar("Salvar PDF")
        semDefeitos()
        fotografar("fluxo-relatorio-exportar")
    }

    @Test
    fun oDeslocamentoEmHorasMostraAContaAntesDeSalvar() {
        comecar()
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        app.onNodeWithText("Escreva em uma frase").performTextInput("Dentista amanhã às 15h")
        fecharTeclado()
        tocar("Tempo de trajeto")
        esperar("horas")
        app.onNodeWithText("horas").performClick()
        app.onNodeWithText("3").performClick()
        semDefeitos()
        fotografar("fluxo-deslocamento")
        app.onNodeWithText("Pronto").performClick()
        esperar("Hora de sair, com alarme")
        semDefeitos()
        app.onNodeWithText("Hora de sair, com alarme").performScrollTo()
        fotografar("fluxo-conta-dos-avisos")
        app.onNodeWithText("Salvar").performClick()
        fun anotado() = casos().itens.listar().filter { it.titulo() == "Dentista" }
        app.waitUntil(20_000) { anotado().isNotEmpty() }
        assertEquals(180, anotado().single().plano().detalhes().trajeto())
    }

    @Test
    fun excluirUmDiaDeixaOsOutros() {
        comecar()
        val dia = LocalDate.now().plusDays(3)
        val id =
            casos()
                .itens
                .salvar(
                    null,
                    PlanoDeItem.de(TipoDeItem.LEMBRETE, Titulo("Regar as plantas"))
                        .quando(
                            Quando.em(LocalDate.now(), LocalTime.of(20, 0))
                                .repetindo(Recorrencia.diaria())
                        ),
                )
        abrirPorFora("item/$id/$dia")
        tocar("Excluir")
        esperar("Só este dia")
        semDefeitos()
        fotografar("fluxo-excluir")
        app.onAllNodesWithText("Excluir").onLast().performClick()
        fun noDia(data: LocalDate) =
            casos().agenda.consultar(Periodo.dia(data)).single().itens().map { it.titulo() }
        app.waitUntil(20_000) { noDia(dia).isEmpty() }
        assertEquals(listOf("Regar as plantas"), noDia(dia.plusDays(1)))
        esperar("Desfazer")
        app.onNodeWithText("Desfazer").performClick()
        app.waitUntil(20_000) { noDia(dia).isNotEmpty() }
    }

    @Test
    fun editarSoEsteDiaDeixaOsOutrosComoEstavam() {
        comecar()
        val dia = LocalDate.now().plusDays(3)
        val id =
            casos()
                .itens
                .salvar(
                    null,
                    PlanoDeItem.de(TipoDeItem.LEMBRETE, Titulo("Regar as plantas"))
                        .quando(
                            Quando.em(LocalDate.now(), LocalTime.of(20, 0))
                                .repetindo(Recorrencia.diaria())
                        ),
                )
        abrirPorFora("item/$id/$dia")
        esperar("Regar as plantas")
        app.onNodeWithContentDescription("Editar").performClick()
        esperar("Editar quais dias?")
        semDefeitos()
        fotografar("fluxo-editar-alcance")
        app.onNodeWithText("Editar").performClick()
        esperar("Salvar")
        app.waitForIdle()
        app.onNodeWithText("Só este dia: ", substring = true).assertExists()
        semDefeitos()
        fotografar("fluxo-editar-so-este-dia")
        app.onNodeWithText("Regar as plantas").performTextReplacement("Regar a horta")
        fecharTeclado()
        app.onNodeWithText("Salvar").performClick()
        fun noDia(data: LocalDate) =
            casos().agenda.consultar(Periodo.dia(data)).single().itens().map { it.titulo() }
        app.waitUntil(20_000) { noDia(dia) == listOf("Regar a horta") }
        assertEquals(listOf("Regar as plantas"), noDia(dia.plusDays(1)))
        esperar("Regar a horta")
    }

    private fun duplicarParaSexta() {
        tocar("Duplicar rotina")
        esperar("Trabalho (cópia)")
        app.onNodeWithContentDescription("sexta-feira").performScrollTo().performClick()
        esperar("Trabalho também vale: sex. O que for igual nas duas aparece e avisa uma vez só.")
        semDefeitos()
        fotografar("fluxo-rotina-duplicada")
        app.onNodeWithText("Trabalho (cópia)").performScrollTo().performTextReplacement("Sexta")
        fecharTeclado()
        app.onNodeWithText("Salvar rotina").performClick()
        app.waitUntil(20_000) { casos().rotinas.listar().size == 2 }
        val (sexta, trabalho) =
            casos().rotinas.listar().partition { it.nome().texto() == "Sexta" }
        val almocos = casos().itens.listar().filter { it.titulo() == "Almoço" }
        assertEquals(
            setOf(sexta.single().id(), trabalho.single().id()),
            almocos.map { it.plano().rotina().get() }.toSet(),
        )
        assertEquals(2, almocos.size)
    }

    @Test
    fun oOlhoMostraASenhaDoBackup() {
        comecar()
        abrirAjustes("Privacidade e backup")
        tocar("Backup")
        esperar("Senha com pelo menos 10 caracteres")
        app.onNodeWithText("Senha com pelo menos 10 caracteres").performTextInput("exemplo-1234")
        fun visivel() =
            app.onNodeWithText("Senha com pelo menos 10 caracteres")
                .fetchSemanticsNode()
                .config[SemanticsProperties.EditableText]
                .text
        assertEquals("•".repeat(12), visivel())
        app.onNodeWithContentDescription("Mostrar a senha").performClick()
        app.waitForIdle()
        assertEquals("exemplo-1234", visivel())
        semDefeitos()
        app.onNodeWithContentDescription("Esconder a senha").performClick()
        app.onNodeWithContentDescription("Mostrar a senha").assertExists()
    }

    @Test
    fun aTecnicaSeEscolheAntesDeComecar() {
        comecar()
        casos()
            .itens
            .salvar(null, PlanoDeItem.de(TipoDeItem.TAREFA, Titulo("Montar a planilha")))
        abrirSemData()
        esperar("Montar a planilha")
        app.onNodeWithText("Montar a planilha").performClick()
        esperar("Começar")
        app.onNodeWithText("Começar").performScrollTo().performClick()
        esperar("Como você quer trabalhar?")
        app.onNodeWithText("Pomodoro").performScrollTo().performClick()
        app.onNodeWithText("Começar agora").performClick()
        esperar("Mudar a técnica")
        assertEquals(MetodoDeFoco.POMODORO, casos().foco.atual().get().metodo())
        fotografar("fluxo-foco")
        casos().foco.descartar()
    }

    @Test
    fun voltarNoAnotarDesfazUmPassoPorVez() {
        comecar()
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        app.onNodeWithText("Lembrete").performScrollTo().performClick()
        esperar("Quando")
        app.onNodeWithContentDescription("Trocar o tipo").performClick()
        esperar("Compromisso")
        app.onNodeWithContentDescription("Voltar").performClick()
        esperar("Quando")
        app.onNodeWithContentDescription("Voltar").performClick()
        esperarHoje()
    }

    /** Responde como quem compra por impulso e chega ao parecer. */
    private fun compraPorImpulso() {
        tocarEmApoio("Decidir com calma")
        tocar("Comprar algo")
        esperar("O que é?")
        app.onNodeWithText("O que é?").performTextInput("Fone")
        app.onNodeWithText("Quanto custa?").performClick()
        esperar("Pronto")
        listOf("8" to "0,08", "5" to "0,85", "00" to "85,00", "0" to "850,00").forEach {
            (tecla, valor) ->
            app.onNodeWithText(tecla).performClick()
            app.onAllNodesWithText("R$\u00A0$valor").onFirst().assertExists()
        }
        app.onNodeWithText("Pronto").performClick()
        tocar("Continuar")
        esperar("Como você está agora?")
        semDefeitos()
        fotografar("fluxo-calma-pergunta")
        tocar("Bem")
        esperar("Sua regra")
        semDefeitos()
        fotografar("fluxo-calma-regra")
        tocar("Pensar com as perguntas")
        tocar("Descobri hoje")
        tocar("Tenho, e funciona")
        tocar("Nada")
        tocar("Vou parcelar")
        tocar("Bem com a escolha")
        esperar("Não compre agora.")
        app.onNodeWithText("Isso é vontade, não necessidade.").assertExists()
        semDefeitos()
        fotografar("fluxo-calma-parecer")
    }

    @Test
    fun decidirComCalmaDizNaoEGuardaAEspera() {
        comecar()
        compraPorImpulso()
        tocar("Colocar em espera")
        esperar("Esperar quanto tempo?")
        semDefeitos()
        fotografar("fluxo-calma-quanto-tempo")
        tocar("15 dias")
        tocar("Reler os meus motivos aqui")
        esperar("O que você precisa agora?")
        abrirAba("Hoje")
        esperar("Desejos")
        app.onNodeWithText("Desejos").performClick()
        esperar("1 de 3 em espera. O app pergunta de novo na data de cada um.")
        semDefeitos()
        fotografar("fluxo-desejos")
        esperar("Fone")
        app.onNodeWithText("Fone").performClick()
        esperar("Não quero mais")
        app.onNodeWithText("Ainda quero").assertDoesNotExist()
        semDefeitos()
        fotografar("fluxo-calma-em-espera")
        assertEquals(Fase.EM_ESPERA, casos().decisoes.decisoes().first().fase())
    }

    @Test
    fun doisToquesGuardamUmaDecisaoSo() {
        comecar()
        compraPorImpulso()
        tocar("Colocar em espera")
        tocar("1 dia")
        esperar("Reler os meus motivos aqui")
        app.onNodeWithText("Reler os meus motivos aqui").performScrollTo().performTouchInput {
            doubleClick()
        }
        esperar("O que você precisa agora?")
        assertEquals(1, casos().decisoes.decisoes().size)
    }

    private fun comprasEmEspera(vararg nomes: String) =
        nomes.forEach { nome ->
            val dilema = Dilema(Caminho.COMPRAR, Titulo(nome), Dinheiro.reais(300), "")
            casos().decisoes.esperar(null, Reflexao.sobre(dilema), 24 * 60, null)
        }

    @Test
    fun comTresComprasEmEsperaUmaSaiParaOutraEntrar() {
        comecar()
        comprasEmEspera("Pedal", "Cadeira", "Relógio")
        compraPorImpulso()
        tocar("Colocar em espera")
        tocar("1 mês")
        tocar("Reler os meus motivos aqui")
        esperar("Você já tem 3 compras em espera")
        semDefeitos()
        fotografar("fluxo-calma-qual-sai")
        tocar("Cadeira")
        esperar("O que você precisa agora?")
        val nomes =
            casos().decisoes.comprasEmEspera().todas().map {
                it.reflexao().dilema().assunto().texto()
            }
        assertEquals(setOf("Pedal", "Relógio", "Fone"), nomes.toSet())
    }

    @Test
    fun comprarPerguntaSeEReporOuAlgoNovo() {
        comecar()
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        app.onNodeWithText("Escreva em uma frase").performTextInput("Comprar um fone")
        esperar("O que é essa compra?")
        fecharTeclado()
        semDefeitos()
        fotografar("fluxo-comprar-o-que-e")
        tocar("Algo novo")
        esperar("Quanto custa?")
        app.onNodeWithText("Fone").assertExists()
        assertTrue(casos().itens.listar().none { it.titulo().contains("fone", true) })
    }

    @Test
    fun oQueNaoTemDiaFicaNosBotoesDeHoje() {
        comecar()
        app.onNodeWithText("Listas").performClick()
        esperar("Nenhuma lista aberta")
        semDefeitos()
        fotografar("fluxo-listas-vazias")
        app.onNodeWithContentDescription("Voltar").performClick()
        esperarHoje()
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        app.onNodeWithText("Escreva em uma frase").performTextInput("Mercado: café, pão")
        esperar("Salvar")
        fecharTeclado()
        app.onNodeWithText("Salvar").performClick()
        esperar("Guardado em Listas")
        app.onNodeWithText("Ver").performClick()
        esperar("Terminei a lista")
        app.onNodeWithContentDescription("Concluir Café").performClick()
        app.waitUntil(20_000) {
            val lista = casos().guardados.consultar().itens(Guardados.Parte.LISTAS).first()
            lista.item().etapas(lista.dia()).feitas() == 1
        }
        semDefeitos()
        fotografar("fluxo-listas")
        app.onNodeWithContentDescription("Voltar").performClick()
        app.waitUntil(20_000) { botaoCom("Listas", 1) }
        fotografar("fluxo-hoje-com-listas")
        app.onNodeWithText("Listas").performClick()
        tocar("Terminei a lista")
        esperar("Nenhuma lista aberta")
    }

    @Test
    fun aLupaDaAgendaAchaPeloNome() {
        comecar()
        casos()
            .itens
            .salvar(
                null,
                PlanoDeItem.de(TipoDeItem.COMPROMISSO, Titulo("Reunião da equipe"))
                    .quando(Quando.em(LocalDate.now().plusDays(40), LocalTime.of(10, 0))),
            )
        abrirAba("Agenda")
        app.onNodeWithContentDescription("Procurar na agenda").performClick()
        esperar("Escreva um pedaço do nome")
        app.onNodeWithText("Escreva um pedaço do nome").performTextInput("reuniao")
        esperar("Reunião da equipe")
        fecharTeclado()
        semDefeitos()
        fotografar("fluxo-procurar")
        app.onNodeWithText("Reunião da equipe").performClick()
        esperar("Já fui")
    }

    /** O que foi anotado sem data fica atrás de um botão de Hoje. */
    private fun abrirSemData() {
        abrirAba("Apoio")
        esperar("O que você precisa agora?")
        abrirAba("Hoje")
        app.waitUntil(20_000) { botaoCom("Sem data", 1) }
        app.onNodeWithText("Sem data").performClick()
    }

    /** O botão de Hoje junta o nome e a quantidade. */
    private fun botaoCom(nome: String, quantos: Int) =
        app.onAllNodes(hasText(nome) and hasText("$quantos"))
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
            .isNotEmpty()

    @Test
    fun umTextoLongoDemaisNaoFechaOApp() {
        val longo = "Revisar ".repeat(30)
        comecar()
        tocarEmApoio("Decidir com calma")
        tocar("Comprar algo")
        esperar("O que é?")
        app.onNodeWithText("O que é?").performTextInput(longo)
        tocar("Continuar")
        esperar("Como você está agora?")
        repeat(3) { app.onNodeWithContentDescription("Voltar").performClick() }
        esperar("O que você precisa agora?")
        app.onAllNodesWithText("Anotar").onFirst().performClick()
        esperar("Escreva em uma frase")
        app.onNodeWithText("Escreva em uma frase").performTextInput(longo)
        esperar("Descrição (opcional)")
        fecharTeclado()
        app.onNodeWithText("Salvar").performClick()
        esperar("Use um título com até 160 letras")
    }

    @Test
    fun comprarMesmoAssimPedeUmMotivoEVoltarDesfazUmPasso() {
        comecar()
        compraPorImpulso()
        tocar("Comprar mesmo assim")
        esperar("Por que fazer isso agora?")
        app.onNodeWithText("Comprar mesmo assim").assertIsNotEnabled()
        app.onNodeWithContentDescription("Voltar").performClick()
        esperar("Não compre agora.")
        app.onNodeWithContentDescription("Voltar").performClick()
        esperar("Imagine a fatura chegando. Como você se sente?")
        assertTrue(casos().decisoes.decisoes().isEmpty())
    }

    /** Um item pequeno, adiado uma vez: da segunda em diante, a regra de fábrica vale. */
    private fun adiadaUmaVez(): Aviso {
        val aviso = lembrete(Passo.PERGUNTA, Intensidade.LEMBRETE)
        val casos = casos().antesDeAgir
        casos.passar(casos.impulso(Momento.ADIAR).sobre(aviso.item().get(), aviso.dia().get()))
        return aviso
    }

    private fun tentarAdiar(aviso: Aviso) {
        val rota = "freio/${aviso.item().get()}/${aviso.dia().get()}/AMANHA"
        abrirPorFora(rota)
        esperar("Sua regra")
    }

    private fun limparRegras() {
        val banco = Banco.abrir(app.activity)
        banco.openHelper.writableDatabase.execSQL("DELETE FROM ocorrencia")
        banco.close()
    }

    @Test
    fun aTerceiraVezNaSemanaNaoTemExcecao() {
        comecar()
        limparRegras()
        repeat(2) {
            tentarAdiar(adiadaUmaVez())
            semDefeitos()
            fotografar("fluxo-freio-${it + 1}")
            esperar("Abrir exceção")
            tocar("Abrir exceção")
            esperar("Por que hoje?")
            semDefeitos()
            fotografar("fluxo-freio-motivo")
            tocar("Falta pouco para terminar")
            esperarHoje()
        }
        tentarAdiar(adiadaUmaVez())
        esperar("Você já usou as exceções desta semana. Elas voltam na segunda.")
        semDefeitos()
        fotografar("fluxo-freio-sem-excecao")
        assertTrue(app.onAllNodesWithText("Abrir exceção").fetchSemanticsNodes().isEmpty())
        app.onNodeWithContentDescription("Voltar").performClick()
        esperarHoje()
        limparRegras()
    }

    @Test
    fun desligarUmaRegraSoValeAmanha() {
        comecar()
        tocarEmApoio("Minhas regras")
        esperar("Ligadas")
        semDefeitos()
        fotografar("fluxo-regras")
        app.onAllNodes(isToggleable()).onFirst().performClick()
        esperar("Muda amanhã")
        val regra = casos().regras.regras().first { it.mudaAmanha() }
        assertTrue(regra.termos().ligada())
        casos().regras.manter(regra.id())
    }

    @Test
    fun ajustesEstaNoMesmoLugarEmTodasAsAbas() {
        comecar()
        listOf("Agenda", "Rotinas", "Apoio", "Relatórios", "Hoje").forEach { aba ->
            abrirAba(aba)
            app.waitForIdle()
            app.onNodeWithContentDescription("Ajustes").assertExists()
        }
    }

    @Test
    fun umProdutoCompartilhadoJaChegaPreenchido() {
        comecar()
        val envio =
            Intent(app.activity, MainActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(Intent.EXTRA_TEXT, "Cadeira de escritório\nhttps://loja.exemplo/1")
        app.runOnUiThread { app.activity.startActivity(envio) }
        esperar("Quanto custa?")
        app.onNodeWithText("Cadeira de escritório").assertExists()
        semDefeitos()
        fotografar("fluxo-compartilhado")
    }

    @Test
    fun quemNaoEstaBemEncontraApoioENaoUmaBronca() {
        comecar()
        tocarEmApoio("Decidir com calma")
        tocar("Responder no calor do momento")
        esperar("Para quem é?")
        app.onNodeWithText("Para quem é?").performTextInput("Colega")
        tocar("Continuar")
        tocar("Não estou bem")
        esperar("Esta decisão pode esperar.")
        app.onNodeWithText("Ligar para o 188").assertExists()
        semDefeitos()
        fotografar("fluxo-calma-acolher")
    }

    @Test
    fun aAjudaPerguntaOQueImpedeEMostraUmPassoSo() {
        comecar()
        casos()
            .itens
            .salvar(null, PlanoDeItem.de(TipoDeItem.TAREFA, Titulo("Enviar o orçamento")))
        abrirSemData()
        tocar("Enviar o orçamento")
        tocar("Preciso de ajuda")
        esperar("O que está impedindo você agora?")
        semDefeitos()
        fotografar("fluxo-ajuda-pergunta")
        tocar("Não sei por onde começar")
        esperar("Abrir a conversa com quem vai receber")
        semDefeitos()
        fotografar("fluxo-ajuda-passo")
        tocar("Outro passo")
        esperar("Escrever só a primeira frase")
        tocar("Começar por 5 minutos")
        esperar("Mudar a técnica")
        assertEquals(MetodoDeFoco.INICIO_CURTO, casos().foco.atual().get().metodo())
        casos().foco.descartar()
    }

    @Test
    fun oAlarmeTocaNaHoraEParaQuandoAPessoaResponde() {
        comecar()
        abrirAjustes("Avisos e alarmes")
        esperar("Testar um aviso")
        app.onNodeWithText("Testar um aviso").performScrollTo().performClick()
        val avisos = app.activity.getSystemService(NotificationManager::class.java)
        fun tocando() =
            avisos.activeNotifications.firstOrNull { it.notification.channelId == "alarmes" }
        app.waitUntil(100_000) { tocando() != null }
        tocando()!!.notification.contentIntent.send()
        esperar("Parar o som")
        app.onAllNodesWithText("Teste de aviso").onFirst().assertExists()
        fotografar("fluxo-alarme")
        app.onNodeWithText("Já fiz").performClick()
        app.waitUntil(20_000) { tocando() == null }
        // O som para antes de a resposta ser gravada.
        app.waitUntil(20_000) {
            casos().itens.listar().any { it.titulo() == "Teste de aviso" && !it.aberto(diaDe(it)) }
        }
    }

    /** O canal de uma notificação é o que decide se ela toca. */
    private fun canais(titulo: String) =
        app.activity
            .getSystemService(NotificationManager::class.java)
            .activeNotifications
            .map { it.notification }
            .filter { it.extras.getString(Notification.EXTRA_TITLE) == titulo }
            .map { it.channelId }

    @Test
    fun oNaoPerturbeCalaOQueTocaEOQueAindaVaiTocar() {
        comecar()
        val tocando = lembrete(Passo.ABERTURA, Intensidade.ALARME)
        mostrar(tocando)
        app.waitUntil(20_000) { canais("Regar as plantas") == listOf("alarmes") }
        app.onNodeWithContentDescription("Não perturbe").performClick()
        esperar("Até eu desligar")
        semDefeitos()
        fotografar("fluxo-nao-perturbe")
        tocar("Até eu desligar")
        app.onNodeWithText("Ligar").performClick()
        esperar("Os avisos chegam sem som.")
        app.waitUntil(20_000) { canais("Regar as plantas") == listOf("discretos") }
        semDefeitos()
        fotografar("fluxo-nao-perturbe-em-hoje")
        val hora = LocalTime.now().plusMinutes(1).withSecond(0).withNano(0)
        val proximo =
            PlanoDeItem.de(TipoDeItem.REMEDIO, Titulo("Vitamina"))
                .quando(Quando.em(LocalDateTime.now().plusMinutes(1).toLocalDate(), hora))
                .avisando(Antecedencia.nenhuma())
        casos().itens.salvar(null, proximo)
        app.waitUntil(100_000) { canais("Vitamina").isNotEmpty() }
        assertEquals(listOf("discretos"), canais("Vitamina"))
        app.onNodeWithText("Desligar").performClick()
        esperar("Não perturbe desligado")
        assertTrue(casos().silencio.atual().isEmpty)
    }

    @Test
    fun aNotificacaoConversaEGuardaAResposta() {
        comecar()
        val aviso = lembrete(Passo.PERGUNTA, Intensidade.LEMBRETE)
        mostrar(aviso)
        app.waitUntil(20_000) { botao("Ainda não") != null }
        botao("Ainda não")!!.actionIntent.send()
        app.waitUntil(20_000) { botao("Ainda não") == null && botao("Já fiz") == null }
        assertTrue(aberto(aviso))
        mostrar(aviso)
        app.waitUntil(20_000) { botao("Já fiz") != null }
        botao("Já fiz")!!.actionIntent.send()
        app.waitUntil(20_000) { !aberto(aviso) }
    }

    @Test
    fun oCartaoApareceNaTelaQuandoAPessoaPermite() {
        comecar()
        comando("appops set ${app.activity.packageName} SYSTEM_ALERT_WINDOW allow")
        app.waitUntil(20_000) { Settings.canDrawOverlays(app.activity) }
        val aviso = lembrete(Passo.INSISTENCIA, Intensidade.POP_UP)
        mostrar(aviso)
        esperar("Ainda é objetivo de hoje?")
        fotografar("fluxo-cartao")
        app.onNodeWithText("Desistir").performClick()
        app.waitUntil(20_000) { !aberto(aviso) }
    }

    @Test
    fun osAvisosApontamParaTelasQueExistem() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val raiz = "com.fksoftwares.focaai.adapter.in"
        val pacotes = contexto.packageManager
        assertNotNull(
            pacotes.getReceiverInfo(ComponentName(contexto, "$raiz.aviso.AvisosReceiver"), 0)
        )
        assertNotNull(
            pacotes.getReceiverInfo(ComponentName(contexto, "$raiz.widget.AgoraWidget"), 0)
        )
        assertNotNull(
            pacotes.getActivityInfo(ComponentName(contexto, "$raiz.ui.AlarmeActivity"), 0)
        )
        assertNotNull(
            pacotes.getActivityInfo(ComponentName(contexto, "$raiz.ui.PopUpActivity"), 0)
        )
    }
}
