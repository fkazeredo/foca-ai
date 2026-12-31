package com.fksoftwares.focaai

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.fksoftwares.focaai.adapter.`in`.ui.MainActivity
import com.fksoftwares.focaai.adapter.out.aviso.NotificadorAndroidAdapter
import com.fksoftwares.focaai.domain.aviso.Aviso
import com.fksoftwares.focaai.domain.aviso.Intensidade
import com.fksoftwares.focaai.domain.aviso.Mensagem
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalDateTime
import org.junit.Assert.assertNotNull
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
        app.waitUntil(20_000) {
            app.onAllNodesWithText(texto)
                .fetchSemanticsNodes(atLeastOneRootRequired = false)
                .isNotEmpty()
        }

    private fun sairDoTour() {
        app.waitUntil(20_000) {
            app.onAllNodesWithText("Sair do tour").fetchSemanticsNodes().isNotEmpty() ||
                app.onAllNodesWithText("Um minuto").fetchSemanticsNodes().isNotEmpty()
        }
        val tour = app.onAllNodesWithText("Sair do tour")
        if (tour.fetchSemanticsNodes().isNotEmpty()) tour.onFirst().performClick()
        esperar("Um minuto")
    }

    @Test
    fun criarFazerEEncontrarNoHistorico() {
        sairDoTour()
        app.onNodeWithContentDescription("Criar").performClick()
        esperar("O que você quer criar?")
        fotografar("fluxo-criar")
        app.onNodeWithText("Tarefa").performClick()
        esperar("O que precisa ser feito?")
        app.onNodeWithText("O que precisa ser feito?").performTextInput("Separar material")
        app.onNodeWithText("Hora").performClick()
        esperar("Pronto")
        fotografar("fluxo-relogio")
        app.onNodeWithText("Cancelar").performClick()
        app.onNodeWithText("Dia").performClick()
        esperar("Pronto")
        fotografar("fluxo-calendario")
        app.onNodeWithText("Cancelar").performClick()
        app.onNodeWithText("Salvar").performClick()
        esperar("Já fiz")
        app.onAllNodesWithText("Separar material").onFirst().assertExists()
        app.onNodeWithText("Já fiz").performClick()
        esperar("Desfazer")
        app.onNodeWithText("Histórico").performClick()
        esperar("Tempo em foco")
        app.waitForIdle()
        app.onNode(hasScrollAction()).performScrollToNode(hasText("Tarefa concluída"))
        app.onAllNodesWithText("Separar material").onFirst().assertExists()
        fotografar("fluxo-historico")
    }

    @Test
    fun umMinutoFazUmaPerguntaPorVez() {
        sairDoTour()
        app.onNodeWithText("Um minuto").performClick()
        esperar("Quero comprar algo")
        app.onNodeWithText("Quero comprar algo").performClick()
        esperar("Você já queria isso antes de ver o produto?")
        repeat(4) {
            app.onNodeWithText("Não").performClick()
            app.waitForIdle()
        }
        esperar("Você disse que dá para esperar.")
    }

    @Test
    fun oAlarmeTocaNaHoraEParaComUmToque() {
        sairDoTour()
        app.onNodeWithContentDescription("Ajustes").performClick()
        esperar("Testar um alarme")
        app.onNodeWithText("Testar um alarme").performScrollTo().performClick()
        val avisos = app.activity.getSystemService(NotificationManager::class.java)
        fun tocando() =
            avisos.activeNotifications.firstOrNull { it.notification.channelId == "alarmes" }
        app.waitUntil(100_000) { tocando() != null }
        tocando()!!.notification.contentIntent.send()
        esperar("Mais 10 minutos")
        app.onAllNodesWithText("Teste de alarme").onFirst().assertExists()
        fotografar("fluxo-alarme")
        app.onNodeWithText("Parar").performClick()
        app.waitUntil(20_000) { tocando() == null }
    }

    @Test
    fun oAvisoDeCompraAdiadaAbreAsCompras() {
        sairDoTour()
        val origem = Id.novo()
        val aviso =
            Aviso(TipoDeAviso.DESEJO, origem, "Pedal", LocalDateTime.now(), Intensidade.LEMBRETE)
        val notificador = NotificadorAndroidAdapter(app.activity)
        notificador.mostrar(aviso, Mensagem.de(aviso, true))
        val avisos = app.activity.getSystemService(NotificationManager::class.java)
        app.waitUntil(20_000) { avisos.activeNotifications.isNotEmpty() }
        avisos.activeNotifications
            .first { it.notification.channelId == "lembretes" }
            .notification
            .contentIntent
            .send()
        esperar("Adicionar à lista")
        notificador.retirar(aviso)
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
    }
}
