package com.fksoftwares.focaai.adapter.`in`.ui.tour

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

const val CENAS = 5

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
        mostrar("Tudo começa neste botão", "Veja: vou criar uma tarefa de exemplo.", "criar")
        tocar { navegador.criando = true }
        mostrar("Cada tipo tem o seu cadastro", "Tarefa só precisa de um título.", "criar-tarefa")
        tocar {
            navegador.criando = false
            navegador.ir("tarefa-form")
        }
        digitar("Comprar cordas")
        mostrar("Pronto para salvar", "Dia e hora você escolhe tocando, sem digitar.", "salvar")
        tocar {
            ambiente.tarefa.salvar(null, planoDeExemplo()) {
                navegador.aba("hoje")
                ambiente.hoje.carregar()
            }
        }

        abrirCena(1)
        mostrar("Ela já está no seu dia", "Toque no círculo quando terminar.", "quando-der")
        mostrar(
            "O cartão azul responde “e agora?”",
            "Ele mostra uma coisa por vez e o próximo passo.",
            "agora",
        )

        abrirCena(2)
        mostrar("Um toque para começar", "Vou iniciar um bloco de foco.", "comecar")
        tocar {
            ambiente.hoje.estado().value?.proximaAcao()?.ifPresent {
                ambiente.foco.comecar(it) { navegador.aba("foco") }
            }
        }
        mostrar("O tempo está correndo", "Ele continua mesmo com a tela apagada.", "cronometro")
        mostrar(
            "Lembrou de outra coisa?",
            "Anote aqui e continue. Depois ela espera por você em Listas.",
            "anotar",
        )

        abrirCena(3)
        mostrar("Agora a Agenda", "Vou abrir o dia de hoje.", "aba-agenda")
        tocar { navegador.aba("agenda") }
        mostrar(
            "Seu dia em escala",
            "Compromissos, tarefas e rotinas juntos. O trajeto já entra na conta.",
            "agenda-dia",
        )

        abrirCena(4)
        mostrar("E o que você já fez?", "Fica tudo no Histórico.", "aba-historico")
        tocar { navegador.aba("historico") }
        mostrar(
            "Sua semana de relance",
            "Tempo de foco, tarefas feitas e o que foi adiado, com hora.",
            "grafico",
        )
        encerrar()
    }
}
