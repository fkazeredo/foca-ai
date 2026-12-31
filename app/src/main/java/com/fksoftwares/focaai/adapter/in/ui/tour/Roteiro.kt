package com.fksoftwares.focaai.adapter.`in`.ui.tour

import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.tela.Rascunho
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

const val CENAS = 5
private const val TEMPO_DE_LEITURA = 4500L

/** O que o tour mostra neste instante. */
@Stable
class Palco(private val sozinho: Boolean) {
    var cena by mutableIntStateOf(0)
        private set

    @get:StringRes var titulo by mutableStateOf<Int?>(null)
        private set

    @get:StringRes var texto by mutableStateOf<Int?>(null)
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
    suspend fun mostrar(@StringRes titulo: Int, @StringRes texto: Int, alvo: String?) {
        this.titulo = titulo
        this.texto = texto
        this.alvo = alvo
        esperarLeitura(TEMPO_DE_LEITURA)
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
suspend fun encenar(palco: Palco, ambiente: Ambiente, navegador: Navegador, exemplo: String) {
    delay(500)
    with(palco) {
        abrirCena(0)
        mostrar(R.string.tudo_comeca_neste_botao, R.string.veja_vou_anotar_uma_coisa_de, "anotar")
        tocar { navegador.ir("anotar") }
        mostrar(R.string.escreva_do_seu_jeito, R.string.ou_toque_no_microfone_e_fale, "texto")
        digitar(exemplo)
        mostrar(
            R.string.o_tipo_aparece_sozinho,
            R.string.cada_tipo_so_pede_o_que,
            "tipo",
        )
        mostrar(
            R.string.pronto_para_salvar,
            R.string.dia_e_hora_voce_escolhe_tocando,
            "salvar",
        )
        tocar {
            val cadastro = ambiente.item.cadastro().value ?: return@tocar
            val planos = Rascunho().apply { texto = exemplo }.planos(cadastro)
            ambiente.item.salvar(null, planos, R.string.salvo, navegador::voltar)
        }

        abrirCena(1)
        mostrar(R.string.ja_esta_no_seu_dia, R.string.toque_no_circulo_quando_terminar, "daqui")
        mostrar(
            R.string.o_cartao_azul_responde_e_agora,
            R.string.ele_mostra_uma_coisa_por_vez,
            "agora",
        )

        abrirCena(2)
        mostrar(
            R.string.um_toque_para_comecar,
            R.string.antes_voce_escolhe_como_quer_trabalhar,
            "comecar",
        )
        tocar {
            ambiente.hoje.estado().value?.proximaAcao()?.ifPresent {
                navegador.ir("comecar/${it.item().id()}/${it.item().dia()}")
            }
        }
        mostrar(
            R.string.cinco_minutos_ja_bastam,
            R.string.ou_escolha_pomodoro_flowtime_tempo_livre,
            "comecar-agora",
        )
        tocar {
            ambiente.hoje.estado().value?.proximaAcao()?.ifPresent {
                ambiente.foco.comecar(it.item(), MetodoDeFoco.INICIO_CURTO) {
                    navegador.trocar("foco")
                }
            }
        }
        mostrar(
            R.string.o_tempo_esta_correndo,
            R.string.da_para_mudar_a_tecnica_aqui,
            "cronometro",
        )
        mostrar(
            R.string.lembrou_de_outra_coisa,
            R.string.anote_aqui_e_continue_depois_ela,
            "anotar-no-foco",
        )

        abrirCena(3)
        mostrar(R.string.agora_a_agenda, R.string.vou_abrir_o_dia_de_hoje, "aba-agenda")
        tocar { navegador.aba("agenda") }
        mostrar(R.string.seu_dia_em_escala, R.string.tudo_junto_com_a_duracao_de, "agenda-dia")
        mostrar(R.string.e_o_que_voce_ja_fez, R.string.fica_do_outro_lado_em_ja, "ja-foi")
        tocar { navegador.ir("agenda/passado") }
        mostrar(
            R.string.sua_semana_de_relance,
            R.string.tempo_de_foco_o_que_foi,
            "grafico",
        )

        abrirCena(4)
        mostrar(R.string.o_que_se_repete_mora_aqui, R.string.vou_abrir_as_rotinas, "aba-rotinas")
        tocar { navegador.aba("rotinas") }
        mostrar(
            R.string.cada_rotina_tem_seus_dias,
            R.string.no_mesmo_dia_cabem_varias_e,
            "rotina",
        )
        mostrar(
            R.string.precisa_de_um_empurrao,
            R.string.destravar_esta_no_alto_de_todas,
            "destravar",
        )
        encerrar()
    }
}
