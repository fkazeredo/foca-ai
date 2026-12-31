package com.fksoftwares.focaai.adapter.`in`.ui.tour

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.tela.Rascunho
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

const val CENAS = 5
private const val EXEMPLO = "Comprar cordas"

/** O que o tour mostra neste instante. */
@Stable
class Palco(private val sozinho: Boolean) {
    var cena by mutableIntStateOf(0)
        private set

    var titulo by mutableStateOf("")
        private set

    var texto by mutableStateOf("")
        private set

    var alvo by mutableStateOf<String?>(null)
        private set

    var tocando by mutableStateOf(false)
        private set

    var digitado by mutableStateOf<String?>(null)
        private set

    var pausado by mutableStateOf(false)
    var terminou by mutableStateOf(false)
        private set

    private var avancos by mutableIntStateOf(0)

    fun avancar() {
        pausado = false
        avancos++
    }

    fun abrirCena(numero: Int) {
        cena = numero
    }

    /** Mostra uma frase apontando para uma peça da tela e espera dar tempo de ler. */
    suspend fun mostrar(titulo: String, texto: String, alvo: String?) {
        this.titulo = titulo
        this.texto = texto
        this.alvo = alvo
        esperarLeitura(1600L + (titulo.length + texto.length) * 45L)
    }

    private suspend fun esperarLeitura(milissegundos: Long) {
        val antes = avancos
        if (!sozinho) {
            snapshotFlow { avancos }.first { it > antes }
            return
        }
        var falta = milissegundos
        while (falta > 0 && avancos == antes) {
            withTimeoutOrNull(100) { snapshotFlow { avancos }.first { it > antes } }
            if (!pausado) falta -= 100
        }
    }

    suspend fun tocar(acao: () -> Unit) {
        tocando = true
        delay(420)
        tocando = false
        acao()
        delay(480)
    }

    suspend fun digitar(frase: String) {
        for (fim in 1..frase.length) {
            digitado = frase.take(fim)
            delay(55)
        }
        delay(300)
    }

    fun encerrar() {
        alvo = null
        terminou = true
    }
}

/** As cinco cenas. Tudo acontece nas telas de verdade, com dados de exemplo. */
suspend fun encenar(palco: Palco, ambiente: Ambiente, navegador: Navegador) {
    delay(500)
    with(palco) {
        abrirCena(0)
        mostrar("Tudo começa neste botão", "Veja: vou anotar uma coisa de exemplo.", "anotar")
        tocar { navegador.ir("anotar") }
        mostrar("Escreva do seu jeito", "Ou toque no microfone e fale.", "texto")
        digitar(EXEMPLO)
        mostrar(
            "O tipo aparece sozinho",
            "Cada tipo só pede o que precisa. Um toque aqui troca.",
            "tipo",
        )
        mostrar("Pronto para guardar", "Dia e hora você escolhe tocando, sem digitar.", "guardar")
        tocar {
            val cadastro = ambiente.item.cadastro().value ?: return@tocar
            val planos = Rascunho().apply { texto = EXEMPLO }.planos(cadastro)
            ambiente.item.salvar(null, planos, "Guardado", navegador::voltar)
        }

        abrirCena(1)
        mostrar("Já está no seu dia", "Toque no círculo quando terminar.", "daqui")
        mostrar(
            "O cartão azul responde “e agora?”",
            "Ele mostra uma coisa por vez e o próximo passo.",
            "agora",
        )

        abrirCena(2)
        mostrar("Um toque para começar", "Começar uma tarefa já abre o foco.", "comecar")
        tocar {
            ambiente.hoje.estado().value?.proximaAcao()?.ifPresent {
                ambiente.foco.comecar(it.item(), MetodoDeFoco.INICIO) { navegador.ir("foco") }
            }
        }
        mostrar(
            "O tempo está correndo",
            "Cinco minutos para começar. Dá para mudar aqui mesmo.",
            "cronometro",
        )
        mostrar(
            "Lembrou de outra coisa?",
            "Anote aqui e continue. Depois ela espera por você em Tudo.",
            "anotar-no-foco",
        )

        abrirCena(3)
        mostrar("Agora a Agenda", "Vou abrir o dia de hoje.", "aba-agenda")
        tocar { navegador.aba("agenda") }
        mostrar(
            "Seu dia em escala",
            "Tudo junto, com a duração de cada coisa.",
            "agenda-dia",
        )
        mostrar("E o que você já fez?", "Fica do outro lado, em Já foi.", "ja-foi")
        tocar { navegador.ir("agenda/passado") }
        mostrar("Sua semana de relance", "Tempo de foco, o que foi feito e o que foi adiado.", "grafico")

        abrirCena(4)
        mostrar("O que se repete mora aqui", "Vou abrir as Rotinas.", "aba-rotinas")
        tocar { navegador.aba("rotinas") }
        mostrar(
            "Cada rotina tem seus dias",
            "No mesmo dia cabem várias, e dá para desligar uma só hoje.",
            "rotina",
        )
        mostrar(
            "Precisa de um empurrão?",
            "Destravar está no alto de todas as abas.",
            "destravar",
        )
        encerrar()
    }
}
