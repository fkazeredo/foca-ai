package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.decisao.Alternativa
import com.fksoftwares.focaai.domain.decisao.Caminho
import com.fksoftwares.focaai.domain.decisao.ComprasEmEspera
import com.fksoftwares.focaai.domain.decisao.Dilema
import com.fksoftwares.focaai.domain.decisao.Parecer
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar
import com.fksoftwares.focaai.domain.decisao.Reflexao
import com.fksoftwares.focaai.domain.decisao.Veredito
import com.fksoftwares.focaai.domain.regra.Atitude
import com.fksoftwares.focaai.domain.regra.Termos
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.Texto
import com.fksoftwares.focaai.domain.shared.Titulo
import java.time.LocalDate
import kotlinx.coroutines.delay

private const val UMA_HORA = 60
private const val UM_DIA = 24 * UMA_HORA
private const val APOIO_EMOCIONAL = "188"

/** O endereço de uma decisão que ainda não existe. */
private const val NOVA = "nova"

/** O que falta dizer depois do parecer. */
private enum class Complemento {
    TEMPO,
    PLANO,
    RAZAO,
}

/**
 * Os fatos, a regra da pessoa, uma pergunta por vez, o parecer e só então a escolha.
 *
 * @param argumentos vazio, o identificador de uma decisão ou "nova/CAMINHO/texto de outro app"
 */
@Composable
fun CalmaTela(ambiente: Ambiente, navegador: Navegador, argumentos: List<String>) {
    val id = argumentos.firstOrNull()?.takeIf { it != NOVA }?.let { Id.de(it) }
    val deFora = argumentos.getOrNull(1)?.let { Caminho.valueOf(it) }
    val texto = Uri.decode(argumentos.getOrNull(2).orEmpty())
    var caminho by rememberSaveable { mutableStateOf(deFora) }
    var assunto by rememberSaveable {
        mutableStateOf(if (deFora == Caminho.COMPRAR) Dilema.assuntoDe(texto) else "")
    }
    var valor by rememberSaveable { mutableLongStateOf(0) }
    var detalhe by rememberSaveable {
        mutableStateOf(if (deFora == Caminho.RESPONDER) texto else "")
    }
    var perguntando by rememberSaveable { mutableStateOf(false) }
    var respostas by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var complemento by rememberSaveable { mutableStateOf<Complemento?>(null) }
    var fimDaPausa by rememberSaveable { mutableLongStateOf(0) }
    var pausaDaResposta by rememberSaveable { mutableStateOf(false) }
    var regraVista by rememberSaveable { mutableStateOf(id != null) }
    /** Quantos minutos esperar e, se já há compras demais, à espera de qual delas sai. */
    var minutos by rememberSaveable { mutableIntStateOf(0) }
    var plano by rememberSaveable { mutableStateOf<PlanoSeVoltar?>(null) }
    var trocando by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(ambiente) {
        ambiente.rua.carregar()
        ambiente.calma.carregar()
        onPauseOrDispose {}
    }
    LaunchedEffect(id) { if (id != null) ambiente.calma.abrir(id) }
    val anterior = ambiente.calma.aberta().observar()?.takeIf { it.decisao().id() == id }
    LaunchedEffect(anterior) {
        if (anterior == null || caminho != null) return@LaunchedEffect
        val dilema = anterior.decisao().reflexao().dilema()
        assunto = dilema.assunto().texto()
        valor = dilema.valor().emCentavos()
        detalhe = dilema.detalhe()
        caminho = dilema.caminho()
    }
    val envio = novoEnvio()
    fun pausar(minutos: Int) {
        ambiente.calma.registrarPausa()
        fimDaPausa = System.currentTimeMillis() + minutos * 60_000L
    }
    fun desfazerResposta() {
        respostas = ArrayList(respostas.dropLast(1))
        if (respostas.isEmpty()) regraVista = id != null
    }
    fun voltar() {
        when {
            fimDaPausa > 0 -> {
                fimDaPausa = 0
                if (pausaDaResposta) desfazerResposta()
                pausaDaResposta = false
            }
            trocando -> trocando = false
            complemento == Complemento.PLANO && caminho == Caminho.COMPRAR ->
                complemento = Complemento.TEMPO
            complemento != null -> complemento = null
            respostas.isNotEmpty() -> desfazerResposta()
            perguntando -> perguntando = false
            caminho != null && id == null && deFora == null -> caminho = null
            else -> navegador.voltar()
        }
    }
    BackHandler { voltar() }
    PaginaInterna(t(R.string.decidir_com_calma), ::voltar) {
        val atual = caminho
        if (fimDaPausa > 0) {
            val seguir = {
                fimDaPausa = 0
                pausaDaResposta = false
            }
            Pausa(
                fimDaPausa,
                aoVoltar = ::voltar,
                aoEncerrar = if (pausaDaResposta) seguir else navegador::voltar,
                aoPensar = if (pausaDaResposta) null else seguir,
            ) {
                pausar(2)
            }
            return@PaginaInterna
        }
        if (atual == null) {
            if (id == null) Escolher({ caminho = it }) { pausar(2) }
            return@PaginaInterna
        }
        if (!perguntando) {
            CampoDeTexto(assunto, atual.perguntaDoAssunto(), ditado = true) {
                assunto = it.take(Titulo.LIMITE)
            }
            if (atual.envolveDinheiro())
                EscolhaDeValor(t(R.string.quanto_custa_2), valor) { valor = it }
            atual.perguntaDoDetalhe()?.let { pergunta ->
                CampoDeTexto(detalhe, pergunta, linhas = 3) { detalhe = it }
            }
            Combinado(ambiente)
            BotaoPrincipal(
                t(R.string.continuar),
                Modifier.fillMaxWidth(),
                ativo = assunto.isNotBlank(),
            ) {
                perguntando = true
            }
            return@PaginaInterna
        }
        val dilema = Dilema(atual, Titulo(assunto), Dinheiro.centavos(valor), detalhe)
        val reflexao =
            Reflexao.reconstituir(dilema, respostas.map { Alternativa.valueOf(it) })
        val compras = ambiente.calma.painel().observar()?.compras
        fun gravar(sai: Id?) =
            ambiente.calma.esperar(envio, id, reflexao, minutos, plano, sai, navegador::voltar)
        fun esperar(quantos: Int, escolhido: PlanoSeVoltar?) {
            minutos = quantos
            plano = escolhido
            val cabe =
                atual != Caminho.COMPRAR ||
                    reflexao.naoEstaBem() ||
                    compras?.temLugarPara(id) != false
            if (cabe) gravar(null) else trocando = true
        }
        fun cumprir(termos: Termos) {
            if (termos.atitude() == Atitude.ESPERAR) esperar(termos.espera(), null)
            else ambiente.calma.naoFazer(envio, id, reflexao, navegador::voltar)
        }
        when {
            trocando && compras != null ->
                EscolherQualSai(compras, { gravar(it) }) {
                    ambiente.calma.naoFazer(envio, id, reflexao, navegador::voltar)
                }
            reflexao.naoEstaBem() -> Acolher({ pausar(5) }) { esperar(UM_DIA, null) }
            respostas.isNotEmpty() && !regraVista ->
                RegraAntesDasPerguntas(ambiente, dilema, { regraVista = true }, ::cumprir)
            !reflexao.terminou() ->
                Pergunta(reflexao) {
                    respostas = ArrayList(respostas + it.name)
                    if (reflexao.responder(it).pedePausa() && respostas.size == 1) {
                        pausaDaResposta = true
                        pausar(2)
                    }
                }
            else ->
                Decidir(
                    ambiente,
                    navegador,
                    envio,
                    id,
                    reflexao,
                    complemento,
                    { complemento = it },
                    { minutos = it },
                    { esperar(minutos, it) },
                    ::cumprir,
                )
        }
    }
}

/** A regra combinada com calma vem antes das perguntas. Sem regra, elas seguem direto. */
@Composable
private fun RegraAntesDasPerguntas(
    ambiente: Ambiente,
    dilema: Dilema,
    aoPensar: () -> Unit,
    aoCumprir: (Termos) -> Unit,
) {
    DisposableEffect(ambiente) {
        ambiente.freio.consultar(dilema.caminho().momento()) { it.custando(dilema.valor()) }
        onDispose { ambiente.freio.esquecerPrevia() }
    }
    val visto = ambiente.freio.previa().observar() ?: return
    val termos = visto.freada?.termos()
    if (termos == null) {
        LaunchedEffect(visto) { aoPensar() }
        return
    }
    Apoio(dilema.resumo())
    CartaoDaRegra(termos)
    BotaoPrincipal(termos.aoSeguir(), Modifier.fillMaxWidth()) {
        ambiente.freio.seguir(visto) {}
        aoCumprir(termos)
    }
    BotaoSuave(t(R.string.pensar_com_as_perguntas), Modifier.fillMaxWidth(), aoTocar = aoPensar)
}

/** São poucas de propósito. Com todos os lugares ocupados, entrar uma é deixar outra passar. */
@Composable
private fun EscolherQualSai(
    compras: ComprasEmEspera,
    aoEscolher: (Id) -> Unit,
    aoDesistir: () -> Unit,
) {
    Text(
        t(R.string.voce_ja_tem_x_compras_em, compras.todas().size),
        style = MaterialTheme.typography.headlineSmall,
    )
    Apoio(t(R.string.para_esta_entrar_escolha_uma_para))
    GrupoDeLinhas(compras.todas()) {
        Linha(it.resumo(), aoTocar = { aoEscolher(it.id()) }, fim = { Seta() })
    }
    BotaoSuave(Caminho.COMPRAR.naoFazer(), Modifier.fillMaxWidth(), aoTocar = aoDesistir)
}

@Composable
private fun Escolher(aoEscolher: (Caminho) -> Unit, aoPausar: () -> Unit) {
    Text(t(R.string.o_que_voce_esta_para_fazer), style = MaterialTheme.typography.headlineSmall)
    GrupoDeLinhas(Caminho.entries, Modifier.alvo("impulsos")) {
        Linha(
            it.nome(),
            detalhe = it.explicacao(),
            aoTocar = { aoEscolher(it) },
            fim = { Seta() },
        )
    }
    BotaoSuave(t(R.string.so_quero_uma_pausa), Modifier.fillMaxWidth(), aoTocar = aoPausar)
}

/** O que a pessoa combinou antes de sair, quando o Modo Rua está ligado. */
@Composable
private fun Combinado(ambiente: Ambiente) {
    val saida = ambiente.rua.estado().observar()?.aberta?.orElse(null) ?: return
    if (saida.combinado().isEmpty()) return
    Destaque {
        Text(t(R.string.antes_de_sair_voce_combinou), style = MaterialTheme.typography.labelMedium)
        Text(saida.combinado(), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Pergunta(reflexao: Reflexao, aoResponder: (Alternativa) -> Unit) {
    val pergunta = reflexao.perguntaAtual().orElse(null) ?: return
    Apoio(reflexao.dilema().resumo())
    Apoio(t(R.string.pergunta_x_de_x, reflexao.numeroDaPergunta(), reflexao.quantasPerguntas()))
    Text(
        pergunta.texto().ler(),
        Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.headlineSmall,
    )
    GrupoDeLinhas(pergunta.alternativas()) {
        Linha(it.texto().ler(), aoTocar = { aoResponder(it) }, fim = { Seta() })
    }
}

@Composable
private fun Decidir(
    ambiente: Ambiente,
    navegador: Navegador,
    envio: String,
    id: Id?,
    reflexao: Reflexao,
    complemento: Complemento?,
    aoComplementar: (Complemento) -> Unit,
    aoEscolherOTempo: (Int) -> Unit,
    aoEsperar: (PlanoSeVoltar) -> Unit,
    aoCumprir: (Termos) -> Unit,
) {
    LaunchedEffect(reflexao.respostas()) { ambiente.calma.avaliar(id, reflexao) }
    DisposableEffect(ambiente) { onDispose { ambiente.calma.esquecerParecer() } }
    val parecer = ambiente.calma.parecer().observar() ?: return
    val fechar = { navegador.voltar() }
    val dilema = reflexao.dilema()
    fun fazer(razao: String) {
        val agir = { ambiente.calma.fazer(envio, id, reflexao, razao, fechar) }
        if (id != null && parecer.regra().isEmpty) return agir()
        ambiente.freio.antes(
            dilema.caminho().momento(),
            { it.custando(dilema.valor()) },
            { aoCumprir(it) },
            agir,
        )
    }
    when (complemento) {
        Complemento.TEMPO -> {
            Text(t(R.string.esperar_quanto_tempo), style = MaterialTheme.typography.headlineSmall)
            EscolhaDeEspera(
                LocalDate.now(),
                parecer.minimoDeEspera().emDias(),
                parecer.minutosDeEspera().emDias(),
            ) {
                aoEscolherOTempo(it * UM_DIA)
                aoComplementar(Complemento.PLANO)
            }
        }
        Complemento.PLANO -> EscolherPlano(aoEsperar)
        Complemento.RAZAO ->
            DizerPorQue(dilema.caminho(), ::fazer)
        null -> {
            Apoio(dilema.resumo())
            CartaoDoParecer(parecer)
            Escolhas(
                parecer,
                dilema.caminho(),
                aoEsperar = {
                    aoEscolherOTempo(parecer.minutosDeEspera())
                    aoComplementar(
                        if (dilema.caminho() == Caminho.COMPRAR) Complemento.TEMPO
                        else Complemento.PLANO
                    )
                },
                aoNaoFazer = { ambiente.calma.naoFazer(envio, id, reflexao, fechar) },
                aoFazer = {
                    if (parecer.veredito() == Veredito.FAZ_SENTIDO)
                        fazer("")
                    else aoComplementar(Complemento.RAZAO)
                },
            )
        }
    }
}

@Composable
private fun CartaoDoParecer(parecer: Parecer) {
    val par =
        when (parecer.veredito()) {
            Veredito.FAZ_SENTIDO -> cores.rotina
            Veredito.ESPERE -> cores.alarme
            Veredito.NAO_AGORA -> cores.compromisso
        }
    val principal =
        if (parecer.veredito() == Veredito.FAZ_SENTIDO) parecer.aFavor() else parecer.contra()
    Cartao(cor = par.fundo, corDoTexto = par.texto) {
        Text(parecer.titulo().ler(), style = MaterialTheme.typography.headlineMedium)
        principal.forEach { Text(it.ler(), style = MaterialTheme.typography.bodyLarge) }
        parecer.conclusao().orElse(null)?.let {
            Text(it.ler(), style = MaterialTheme.typography.titleMedium)
        }
    }
    val outros =
        if (parecer.veredito() == Veredito.FAZ_SENTIDO) parecer.contra() else parecer.aFavor()
    if (outros.isNotEmpty())
        Fatos(
            if (parecer.veredito() == Veredito.FAZ_SENTIDO) t(R.string.pesa_contra)
            else t(R.string.pesa_a_favor),
            outros,
        )
    parecer.regra().orElse(null)?.let { Fatos(t(R.string.sua_regra), listOf(it)) }
    parecer.historico().orElse(null)?.let { Fatos(t(R.string.seu_historico), listOf(it)) }
}

@Composable
fun Fatos(titulo: String, textos: List<Texto>) {
    Cartao {
        Apoio(titulo)
        textos.forEach { Text(it.ler(), style = MaterialTheme.typography.titleSmall) }
    }
}

/** O botão principal é o que os fatos recomendam. Os outros continuam à vista. */
@Composable
private fun Escolhas(
    parecer: Parecer,
    caminho: Caminho,
    aoEsperar: () -> Unit,
    aoNaoFazer: () -> Unit,
    aoFazer: () -> Unit,
) {
    val inteiro = Modifier.fillMaxWidth()
    val esperar =
        if (caminho == Caminho.COMPRAR) t(R.string.colocar_em_espera)
        else esperar(parecer.minutosDeEspera())
    if (parecer.veredito() == Veredito.FAZ_SENTIDO) {
        BotaoPrincipal(caminho.fazer(false), inteiro, aoTocar = aoFazer)
        BotaoSuave(esperar, inteiro, aoTocar = aoEsperar)
        BotaoDeTexto(caminho.naoFazer(), inteiro, aoTocar = aoNaoFazer)
    } else {
        BotaoPrincipal(esperar, inteiro, aoTocar = aoEsperar)
        BotaoSuave(caminho.naoFazer(), inteiro, aoTocar = aoNaoFazer)
        BotaoDeTexto(caminho.fazer(true), inteiro, aoTocar = aoFazer)
    }
}

/** Uma regra pode pedir um dia e meio: arredonda para cima, e nunca encurta. */
private fun Int.emDias() = (this + UM_DIA - 1) / UM_DIA

@Composable
private fun esperar(minutos: Int): String =
    when {
        minutos < UMA_HORA -> t(R.string.esperar_x_minutos, minutos)
        minutos == UMA_HORA -> t(R.string.esperar_1_hora)
        minutos < UM_DIA -> t(R.string.esperar_x_horas, minutos / UMA_HORA)
        minutos == UM_DIA -> t(R.string.esperar_ate_amanha)
        else -> t(R.string.esperar_x_dias, minutos / UM_DIA)
    }

/** Decidir agora, com calma, o que fazer quando a vontade voltar. */
@Composable
private fun EscolherPlano(aoEscolher: (PlanoSeVoltar) -> Unit) {
    Text(
        t(R.string.se_a_vontade_voltar_antes_disso),
        style = MaterialTheme.typography.headlineSmall,
    )
    GrupoDeLinhas(PlanoSeVoltar.entries) {
        Linha(it.nome(), aoTocar = { aoEscolher(it) }, fim = { Seta() })
    }
    Apoio(t(R.string.o_plano_e_os_seus_motivos))
}

@Composable
private fun DizerPorQue(caminho: Caminho, aoConfirmar: (String) -> Unit) {
    var razao by rememberSaveable { mutableStateOf("") }
    Text(t(R.string.por_que_fazer_isso_agora), style = MaterialTheme.typography.headlineSmall)
    CampoDeTexto(razao, t(R.string.escreva_o_motivo), linhas = 3) { razao = it }
    Apoio(t(R.string.em_3_dias_o_app_mostra))
    BotaoPrincipal(caminho.fazer(true), Modifier.fillMaxWidth(), ativo = razao.isNotBlank()) {
        aoConfirmar(razao)
    }
}

/** Quem não está bem não recebe confronto: recebe tempo e alguém para conversar. */
@Composable
private fun Acolher(aoPausar: () -> Unit, aoGuardar: () -> Unit) {
    val contexto = LocalContext.current
    Text(t(R.string.esta_decisao_pode_esperar), style = MaterialTheme.typography.headlineSmall)
    Apoio(t(R.string.cuide_de_voce_primeiro_o_que))
    BotaoPrincipal(t(R.string.guardar_para_amanha), Modifier.fillMaxWidth(), aoTocar = aoGuardar)
    BotaoSuave(
        t(R.string.fazer_uma_pausa_de_5_minutos),
        Modifier.fillMaxWidth(),
        aoTocar = aoPausar,
    )
    BotaoSuave(
        t(R.string.ligar_para_alguem_de_confianca),
        Modifier.fillMaxWidth(),
        Icons.Rounded.Person,
    ) {
        discar(contexto, "")
    }
    Cartao {
        Text(t(R.string.conversar_com_o_cvv), style = MaterialTheme.typography.titleMedium)
        Apoio(t(R.string.apoio_emocional_gratuito_por_telefone_a))
        BotaoSuave(t(R.string.ligar_para_o_188), Modifier.fillMaxWidth(), Icons.Rounded.Call) {
            discar(contexto, APOIO_EMOCIONAL)
        }
    }
}

/** Abre o telefone com o número pronto. Quem liga é a pessoa. */
private fun discar(contexto: Context, numero: String) {
    try {
        contexto.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numero")))
    } catch (semTelefone: ActivityNotFoundException) {
        return
    }
}

@Composable
private fun Pausa(
    fim: Long,
    aoVoltar: () -> Unit,
    aoEncerrar: () -> Unit,
    aoPensar: (() -> Unit)?,
    aoEsperarMais: () -> Unit,
) {
    var faltam by remember(fim) { mutableLongStateOf((fim - System.currentTimeMillis()) / 1000) }
    LaunchedEffect(fim) {
        while (faltam > 0) {
            delay(250)
            faltam = maxOf(0, (fim - System.currentTimeMillis()) / 1000)
        }
    }
    Text(
        contagem(faltam),
        Modifier.fillMaxWidth().padding(vertical = 20.dp),
        style = MaterialTheme.typography.displayLarge,
        textAlign = TextAlign.Center,
    )
    if (faltam > 0) {
        Text(
            t(R.string.onde_voce_sente_isso_no_corpo),
            style = MaterialTheme.typography.headlineSmall,
        )
        Apoio(t(R.string.respire_normalmente_e_so_observe_veja))
        BotaoDeTexto(t(R.string.voltar), aoTocar = aoVoltar)
        return
    }
    Text(t(R.string.como_esta_agora), style = MaterialTheme.typography.headlineSmall)
    BotaoPrincipal(t(R.string.melhor_posso_seguir), Modifier.fillMaxWidth(), aoTocar = aoEncerrar)
    BotaoSuave(t(R.string.esperar_mais_2_minutos), Modifier.fillMaxWidth(), aoTocar = aoEsperarMais)
    if (aoPensar != null)
        BotaoDeTexto(t(R.string.pensar_com_perguntas), aoTocar = aoPensar)
}
