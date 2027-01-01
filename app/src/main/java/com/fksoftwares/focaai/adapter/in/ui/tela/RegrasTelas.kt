package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.atalho.AntesDeAgirTile
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.RegraEmUso
import com.fksoftwares.focaai.domain.regra.Atitude
import com.fksoftwares.focaai.domain.regra.Momento
import com.fksoftwares.focaai.domain.regra.Sugestao
import com.fksoftwares.focaai.domain.regra.Termos
import com.fksoftwares.focaai.domain.shared.Dinheiro
import java.time.LocalTime

private const val UMA_HORA = 60
private const val UM_DIA = 24 * UMA_HORA

/** Todas as regras, ligadas e desligadas. As de fábrica já seguram o que é mais comum. */
@Composable
fun RegrasTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.regras.carregar()
        onPauseOrDispose {}
    }
    val regras = ambiente.regras.lista().observar()
    PaginaInterna(t(R.string.minhas_regras), navegador::voltar) {
        if (regras == null) return@PaginaInterna
        Apoio(
            t(R.string.o_app_mostra_a_regra_na)
        )
        val (ligadas, desligadas) = regras.partition { it.termos().ligada() }
        Grupo(t(R.string.ligadas), ligadas, ambiente, navegador)
        Grupo(t(R.string.desligadas), desligadas, ambiente, navegador)
        BotaoPrincipal(t(R.string.criar_regra), Modifier.fillMaxWidth()) { navegador.ir("regra") }
        DeForaDoApp()
    }
}

/** As três portas que funcionam de dentro de outro app. */
@Composable
private fun DeForaDoApp() {
    val contexto = LocalContext.current
    val nome = t(R.string.antes_de_agir)
    Secao(t(R.string.avisar_de_fora_do_app))
    Cartao {
        Text(t(R.string.em_uma_loja_compartilhe_o_produto))
        Text(t(R.string.em_uma_conversa_selecione_o_que))
        Text(t(R.string.no_painel_rapido_do_celular_use))
        BotaoSuave(t(R.string.adicionar_ao_painel_rapido), Modifier.fillMaxWidth()) {
            contexto
                .getSystemService(StatusBarManager::class.java)
                .requestAddTileService(
                    ComponentName(contexto, AntesDeAgirTile::class.java),
                    nome,
                    Icon.createWithResource(contexto, R.drawable.ic_aviso),
                    contexto.mainExecutor,
                ) {}
        }
    }
}

@Composable
private fun Grupo(
    titulo: String,
    regras: List<RegraEmUso>,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    if (regras.isEmpty()) return
    Secao(titulo)
    GrupoDeLinhas(regras) { regra ->
        Linha(
            regra.termos().texto().ler(),
            if (regra == regras.first()) Modifier.alvo("regras") else Modifier,
            detalhe = regra.situacao(),
            aoTocar = { navegador.ir("regra/${regra.id()}") },
            fim = {
                Switch(
                    regra.proximos().orElse(regra.termos()).ligada(),
                    { ambiente.regras.ligar(regra.id(), it) },
                )
            },
        )
    }
}

@Composable
private fun RegraEmUso.situacao(): String? =
    when {
        mudaAmanha() && proximos().isEmpty -> t(R.string.acaba_amanha)
        mudaAmanha() -> t(R.string.muda_amanha)
        !termos().ligada() -> null
        seguidas() + excecoes() == 0 -> t(R.string.nao_apareceu_nesta_semana)
        else -> t(
            R.string.nesta_semana_x_seguidas_x_excecoes,
            seguidas().toString(),
            excecoes().toString(),
        )
    }

/** O endereço da regra que o app sugeriu em Hoje e a pessoa quer mudar antes de usar. */
private const val SUGERIDA = "sugerida"

/** @param id nulo para criar uma regra */
@Composable
fun RegraTela(ambiente: Ambiente, navegador: Navegador, id: String?) {
    LaunchedEffect(id) { ambiente.regras.carregar() }
    val regras = ambiente.regras.lista().observar() ?: return
    val regra = regras.firstOrNull { it.id().valor() == id }
    val sugestao =
        if (id != SUGERIDA) null
        else ambiente.hoje.estado().observar()?.sugestao()?.orElse(null)
    if (id != null && regra == null && sugestao == null) return
    FormularioDaRegra(ambiente, navegador, regra, sugestao)
}

@Composable
private fun FormularioDaRegra(
    ambiente: Ambiente,
    navegador: Navegador,
    regra: RegraEmUso?,
    sugestao: Sugestao?,
) {
    val atuais = sugestao?.termos() ?: regra?.proximos()?.orElse(regra.termos())
    val id = sugestao?.regra()?.orElse(null) ?: regra?.id()
    val inicial = atuais ?: Termos.de(Momento.COMPRAR, ambiente.regras.exemplo(Momento.COMPRAR))
    var momento by rememberSaveable { mutableStateOf(inicial.momento()) }
    var limite by rememberSaveable { mutableLongStateOf(inicial.limite().emCentavos()) }
    var depoisDas by rememberSaveable { mutableStateOf(inicial.depoisDas().orElse(null)) }
    var vez by rememberSaveable { mutableIntStateOf(inicial.vez()) }
    var atitude by rememberSaveable { mutableStateOf(inicial.atitude()) }
    var espera by rememberSaveable { mutableIntStateOf(inicial.espera()) }
    var outraCoisa by rememberSaveable { mutableStateOf(inicial.outraCoisa()) }
    var excecoes by rememberSaveable { mutableIntStateOf(inicial.excecoes()) }
    val envio = novoEnvio()

    fun trocar(novo: Momento) {
        val padrao = Termos.de(novo, ambiente.regras.exemplo(novo))
        momento = novo
        atitude = padrao.atitude()
        espera = padrao.espera()
        outraCoisa = padrao.outraCoisa()
        excecoes = padrao.excecoes()
        vez = 1
    }
    fun termos() =
        Termos(
            momento,
            Dinheiro.centavos(limite),
            depoisDas,
            vez,
            atitude,
            espera,
            outraCoisa,
            excecoes,
            true,
        )

    val pronta = atitude != Atitude.OUTRA_COISA || outraCoisa.isNotBlank()
    Formulario(
        if (regra == null) t(R.string.criar_regra) else t(R.string.editar_regra),
        navegador::voltar,
        { ambiente.regras.salvar(envio, id, ::termos, navegador::voltar) },
        podeSalvar = pronta,
    ) {
        if (regra?.mudaAmanha() == true) MudaAmanha(ambiente, navegador, regra)
        if (regra == null && sugestao == null)
            EscolhaEmLista(
                Icons.Rounded.Flag,
                t(R.string.quando_2),
                Momento.entries.map { Opcao(it, it.nome(), it.quemPercebe()) },
                momento,
                ::trocar,
            )
        else Apoio(momento.nome())
        Secao(t(R.string.so_se))
        if (momento.temValor())
            EscolhaDeValor(t(R.string.passar_de), limite, t(R.string.qualquer_valor)) {
                limite = it
            }
        if (momento.contaVezes())
            EscolhaEmLista(
                Icons.Rounded.Repeat,
                t(R.string.a_partir_de),
                listOf(
                    Opcao(1, t(R.string.da_primeira_vez)),
                    Opcao(2, t(R.string.da_segunda_vez)),
                    Opcao(3, t(R.string.da_terceira_vez)),
                ),
                vez,
            ) {
                vez = it
            }
        EscolhaDeHora(
            t(R.string.depois_das),
            depoisDas,
            opcional = true,
            vazio = t(R.string.dia_inteiro),
            sugestao = LocalTime.of(22, 0),
        ) {
            depoisDas = it
        }
        Secao(t(R.string.o_que_eu_faco_no_lugar))
        if (momento.atitudes().size > 1)
            EscolhaEmLista(
                Icons.Rounded.SwapHoriz,
                t(R.string.no_lugar),
                momento.atitudes().map { Opcao(it, it.nome()) },
                atitude,
            ) {
                atitude = it
                if (it == Atitude.ESPERAR && espera == 0) espera = UM_DIA
                if (it == Atitude.OUTRA_COISA && outraCoisa.isBlank())
                    outraCoisa = ambiente.regras.exemplo(momento)
            }
        if (atitude == Atitude.ESPERAR) Espera(momento, espera) { espera = it }
        if (atitude == Atitude.OUTRA_COISA)
            CampoDeTexto(outraCoisa, t(R.string.com_as_minhas_palavras), ditado = true) {
                outraCoisa = it
            }
        Secao(t(R.string.excecoes_por_semana))
        Segmentos((0..Termos.MAXIMO_DE_EXCECOES).map { it to it.toString() }, excecoes) {
            excecoes = it
        }
        Apoio(t(R.string.cada_excecao_pede_10_segundos_e))
        if (pronta) CartaoDaRegra(termos())
        if (regra != null && !regra.deFabrica())
            Excluir(t(R.string.excluir), t(R.string.ela_deixa_de_valer_amanha)) {
                ambiente.regras.apagar(regra.id(), navegador::voltar)
            }
    }
}

@Composable
private fun MudaAmanha(ambiente: Ambiente, navegador: Navegador, regra: RegraEmUso) =
    Destaque {
        Text(t(R.string.hoje_ainda_vale), style = MaterialTheme.typography.labelMedium)
        Text(regra.termos().texto().ler(), style = MaterialTheme.typography.titleMedium)
        BotaoSuave(t(R.string.manter_como_esta)) {
            ambiente.regras.manter(regra.id(), navegador::voltar)
        }
    }

/** Compra espera pelo menos um dia. O resto pode esperar alguns minutos. */
@Composable
private fun Espera(momento: Momento, espera: Int, aoEscolher: (Int) -> Unit) {
    val opcoes =
        if (momento == Momento.COMPRAR)
            listOf(
                UM_DIA to t(R.string.n_1_dia),
                2 * UM_DIA to t(R.string.n_2_dias),
                3 * UM_DIA to t(R.string.n_3_dias),
                7 * UM_DIA to t(R.string.n_7_dias),
            )
        else
            listOf(
                30 to t(R.string.n_30_min),
                UMA_HORA to duracao(UMA_HORA.toLong()),
                UM_DIA to t(R.string.n_1_dia),
                2 * UM_DIA to t(R.string.n_2_dias),
            )
    Text(t(R.string.esperar_quanto_tempo), style = MaterialTheme.typography.titleSmall)
    Segmentos(opcoes, espera, aoEscolher = aoEscolher)
}

/** Aparece em Hoje quando há um padrão. Uma por vez, com a regra já pronta. */
@Composable
fun CartaoDaSugestao(
    sugestao: Sugestao,
    ambiente: Ambiente,
    navegador: Navegador,
    aoResponder: () -> Unit,
) =
    Destaque {
        Text(t(R.string.um_padrao_recente), style = MaterialTheme.typography.labelMedium)
        Text(sugestao.motivo().ler(), style = MaterialTheme.typography.titleMedium)
        if (sugestao.trocar())
            BotaoPrincipal(t(R.string.trocar_o_que_eu_faco), Modifier.fillMaxWidth()) {
                navegador.ir("regra/${sugestao.regra().get()}")
            }
        else {
            Text(t(R.string.regra_pronta_x, sugestao.termos().texto().ler()))
            BotaoPrincipal(t(R.string.usar_esta_regra), Modifier.fillMaxWidth()) {
                ambiente.regras.aceitar(sugestao, aoResponder)
            }
            BotaoSuave(t(R.string.mudar_antes), Modifier.fillMaxWidth()) {
                navegador.ir("regra/$SUGERIDA")
            }
        }
        BotaoDeTexto(t(R.string.agora_nao), Modifier.fillMaxWidth()) {
            ambiente.regras.recusar(sugestao, aoResponder)
        }
    }

@Composable
private fun Momento.nome(): String =
    when (this) {
        Momento.COMPRAR -> t(R.string.for_comprar_algo)
        Momento.GASTAR_MAIS -> t(R.string.for_gastar_alem_do_combinado)
        Momento.RESPONDER -> t(R.string.for_responder_no_calor_do_momento)
        Momento.DESISTIR -> t(R.string.for_desistir_ou_mudar_algo_decidido)
        Momento.LAZER -> t(R.string.pedir_mais_tempo_no_lazer)
        Momento.DORMIR -> t(R.string.pedir_mais_tempo_antes_de_dormir)
        Momento.ADIAR -> t(R.string.adiar_a_mesma_tarefa)
        Momento.PARAR_FOCO -> t(R.string.parar_o_foco_no_meio)
    }

@Composable
private fun Momento.quemPercebe(): String =
    if (contaVezes()) t(R.string.o_app_percebe_sozinho)
    else t(R.string.voce_avisa_em_decidir_com_calma)

@Composable
private fun Atitude.nome(): String =
    when (this) {
        Atitude.ESPERAR -> t(R.string.esperar)
        Atitude.ENCERRAR -> t(R.string.encerrar_as_compras_e_voltar)
        Atitude.PRIMEIRO_PASSO -> t(R.string.fazer_so_o_primeiro_passo)
        Atitude.MAIS_CINCO -> t(R.string.fazer_mais_5_minutos)
        Atitude.OUTRA_COISA -> t(R.string.fazer_outra_coisa)
    }

