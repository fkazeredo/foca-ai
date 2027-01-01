package com.fksoftwares.focaai

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.fksoftwares.focaai.adapter.`in`.ui.Lugar
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.tela.CopiaTela
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.out.memoria.ArquivoMemoriaAdapter
import com.fksoftwares.focaai.application.port.out.ArquivoPort
import com.fksoftwares.focaai.application.port.out.RelogioPort
import com.fksoftwares.focaai.configuration.CasosDeUso
import com.fksoftwares.focaai.configuration.PortasEmMemoria
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.foco.Instante
import com.fksoftwares.focaai.domain.preferencia.Preferencias
import com.fksoftwares.focaai.domain.shared.Frase
import com.fksoftwares.focaai.domain.shared.RegraVioladaException
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val SENHA_ERRADA = "errada-1234"
private const val ARQUIVO = "content://exemplo/foca_ai_backup.foca"

/** Quem acabou de instalar de novo ainda não digitou senha nenhuma. */
class CopiaTest {
    @get:Rule val tela = createComposeRule()

    private val restaurados = mutableListOf<Pair<String, String>>()
    private val criados = mutableListOf<Pair<String, String>>()
    private var escolhido: Uri? = Uri.parse(ARQUIVO)

    private val relogio =
        object : RelogioPort {
            override fun agora(): LocalDateTime = LocalDateTime.of(2026, 12, 31, 10, 0)

            override fun instante() = Instante(1_000_000, 0)
        }

    private val arquivos =
        object : ArquivoPort by ArquivoMemoriaAdapter() {
            override fun criarCopia(destino: String, senha: CharArray) {
                criados += destino to String(senha)
            }

            override fun restaurarCopia(origem: String, senha: CharArray) {
                RegraVioladaException.exigir(
                    String(senha) != SENHA_ERRADA,
                    Frase.ERRO_SENHA_OU_ARQUIVO,
                )
                restaurados += origem to String(senha)
            }
        }

    /** Faz o papel do seletor do Android. */
    private val seletor =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        dispatchResult(requestCode, escolhido)
                    }
                }
        }

    private fun abrir() {
        val portas = PortasEmMemoria.silenciosas(
            relogio,
            FocaAiApplication.idioma(ApplicationProvider.getApplicationContext()),
        )
        portas.arquivo = arquivos
        val ambiente = Ambiente(CasosDeUso(portas), Runnable::run, Runnable::run)
        tela.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides seletor) {
                TemaFoca(Preferencias.iniciais()) {
                    CopiaTela(ambiente, Navegador(listOf(Lugar(0, "copia"))))
                }
            }
        }
    }

    private fun criar() {
        tela.onNodeWithText("Senha com pelo menos 10 caracteres").performTextInput("exemplo-1234")
        tela.onNodeWithText("Criar backup").performScrollTo().performClick()
        tela.waitForIdle()
    }

    @Test
    fun oBackupConferidoFicaNaTelaComONomeDoArquivo() {
        abrir()
        criar()
        assertEquals(listOf(ARQUIVO to "exemplo-1234"), criados)
        tela.onNodeWithText("Backup salvo e conferido").assertExists()
        tela.onNodeWithText("Arquivo: foca_ai_backup.foca").assertExists()
        assertEquals("", tela.defeitosDeLayout().joinToString("\n"))
    }

    @Test
    fun sairSemEscolherOLugarNaoCriaBackup() {
        escolhido = null
        abrir()
        criar()
        assertEquals(emptyList<Pair<String, String>>(), criados)
        tela.onNodeWithText("Backup salvo e conferido").assertDoesNotExist()
    }

    @Test
    fun oArquivoSeEscolheAntesDaSenha() {
        abrir()
        tela.onNodeWithText("Escolher um backup").performScrollTo().performClick()
        tela.onNodeWithText("Restaurar este backup").assertIsNotEnabled()
        tela.onNodeWithText("Senha deste backup").performScrollTo().performTextInput("exemplo-1234")
        tela.onNodeWithText("Restaurar este backup").assertIsEnabled()
        assertEquals("", tela.defeitosDeLayout().joinToString("\n"))
        tela.onNodeWithText("Restaurar este backup").performScrollTo().performClick()
        tela.waitForIdle()
        assertEquals(listOf(ARQUIVO to "exemplo-1234"), restaurados)
        tela.onNodeWithText("Seus dados voltaram").assertExists()
    }

    @Test
    fun aSenhaErradaApareceNaTela() {
        abrir()
        tela.onNodeWithText("Escolher um backup").performScrollTo().performClick()
        tela.onNodeWithText("Senha deste backup").performScrollTo().performTextInput(SENHA_ERRADA)
        tela.onNodeWithText("Restaurar este backup").performScrollTo().performClick()
        tela.onNodeWithText("Não deu para restaurar").assertExists()
        assertEquals("", tela.defeitosDeLayout().joinToString("\n"))
    }
}
