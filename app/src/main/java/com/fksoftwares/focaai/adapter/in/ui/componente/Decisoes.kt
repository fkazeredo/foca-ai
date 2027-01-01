package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.runtime.Composable
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.application.port.`in`.DecisaoEmPauta
import com.fksoftwares.focaai.domain.decisao.Avaliacao
import com.fksoftwares.focaai.domain.decisao.Caminho
import com.fksoftwares.focaai.domain.decisao.Decisao
import com.fksoftwares.focaai.domain.decisao.Dilema
import com.fksoftwares.focaai.domain.decisao.Fase
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar

@Composable
fun Caminho.nome(): String =
    when (this) {
        Caminho.COMPRAR -> t(R.string.comprar_algo)
        Caminho.GASTAR_MAIS -> t(R.string.gastar_alem_do_combinado)
        Caminho.RESPONDER -> t(R.string.responder_no_calor_do_momento)
        Caminho.DESISTIR -> t(R.string.desistir_ou_mudar_algo_decidido)
    }

@Composable
fun Caminho.explicacao(): String =
    when (this) {
        Caminho.COMPRAR -> t(R.string.loja_site_promocao)
        Caminho.GASTAR_MAIS -> t(R.string.o_limite_acabou_e_surgiu_mais)
        Caminho.RESPONDER -> t(R.string.mensagem_ligacao_ou_conversa_dificil)
        Caminho.DESISTIR -> t(R.string.cancelar_sair_trocar_de_plano)
    }

@Composable
fun Caminho.perguntaDoAssunto(): String =
    when (this) {
        Caminho.COMPRAR -> t(R.string.o_que_e)
        Caminho.GASTAR_MAIS -> t(R.string.com_o_que)
        Caminho.RESPONDER -> t(R.string.para_quem_e)
        Caminho.DESISTIR -> t(R.string.o_que_voce_tinha_decidido)
    }

@Composable
fun Caminho.perguntaDoDetalhe(): String? =
    when (this) {
        Caminho.RESPONDER -> t(R.string.o_que_voce_quer_dizer)
        Caminho.DESISTIR -> t(R.string.o_que_voce_quer_fazer_agora)
        else -> null
    }

/** O botão de seguir em frente. Contra o parecer, o nome diz isso. */
@Composable
fun Caminho.fazer(mesmoAssim: Boolean): String =
    when (this) {
        Caminho.COMPRAR -> if (mesmoAssim) t(R.string.comprar_mesmo_assim) else t(R.string.comprar)
        Caminho.GASTAR_MAIS -> if (mesmoAssim) t(R.string.gastar_mesmo_assim) else t(R.string.gastar)
        Caminho.RESPONDER -> if (mesmoAssim) t(R.string.responder_mesmo_assim) else t(R.string.responder)
        Caminho.DESISTIR -> if (mesmoAssim) t(R.string.mudar_mesmo_assim) else t(R.string.mudar)
    }

@Composable
fun Caminho.naoFazer(): String =
    when (this) {
        Caminho.COMPRAR -> t(R.string.desistir_da_compra)
        Caminho.GASTAR_MAIS -> t(R.string.parar_por_aqui_2)
        Caminho.RESPONDER -> t(R.string.nao_responder)
        Caminho.DESISTIR -> t(R.string.manter_o_que_decidi)
    }

@Composable
fun PlanoSeVoltar.nome(): String =
    when (this) {
        PlanoSeVoltar.SAIR_DE_PERTO -> t(R.string.fechar_a_loja_o_app_ou)
        PlanoSeVoltar.FALAR_COM_ALGUEM -> t(R.string.falar_com_alguem_de_confianca)
        PlanoSeVoltar.FAZER_OUTRA_COISA -> t(R.string.fazer_outra_coisa_por_10_minutos)
        PlanoSeVoltar.RELER_OS_MOTIVOS -> t(R.string.reler_os_meus_motivos_aqui)
    }

/** O que a decisão é, em uma linha: "Fone, R$ 850". */
@Composable
fun Dilema.resumo(): String =
    listOfNotNull(assunto().texto(), valor().takeIf { it.positivo() }?.texto()).joinToString(", ")

@Composable
fun DecisaoEmPauta.situacao(): String {
    val decisao = decisao()
    val volta = decisao.voltarEm().orElse(null)
    return when (fase()) {
        Fase.FIM_DA_ESPERA -> t(R.string.a_espera_terminou)
        Fase.VALEU_A_PENA -> t(R.string.valeu_a_pena)
        Fase.EM_ESPERA ->
            t(R.string.em_espera_ate_x_x, volta!!.toLocalDate().curto().lowercase(), volta.hora())
        else ->
            when {
                decisao.escolha() == Decisao.Escolha.NAO_FAZER -> t(R.string.voce_decidiu_nao_fazer)
                decisao.avaliacao().orElse(null) == Avaliacao.VALEU -> t(R.string.valeu_a_pena_2)
                decisao.avaliacao().orElse(null) == Avaliacao.NAO_VALEU -> t(R.string.nao_valeu_a_pena)
                else -> t(R.string.voce_decidiu_fazer)
            }
    }
}
