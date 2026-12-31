package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.domain.decisao.Caminho
import com.fksoftwares.focaai.domain.orientacao.Dica
import com.fksoftwares.focaai.domain.orientacao.Situacao

@Composable
fun Situacao.nome(): String =
    when (this) {
        Situacao.COMECAR -> t(R.string.nao_consigo_comecar)
        Situacao.PRIORIDADES -> t(R.string.esta_tudo_misturado)
        Situacao.DISTRACAO -> t(R.string.perdi_o_foco)
        Situacao.IMPULSO -> t(R.string.quero_decidir_com_calma)
        Situacao.ROTINA -> t(R.string.fiquei_dias_fora)
        Situacao.TEMPO -> t(R.string.nao_consigo_parar)
        Situacao.PAUSA -> t(R.string.preciso_descansar)
        Situacao.NOITE -> t(R.string.preparar_a_noite)
        Situacao.RETOMADA -> t(R.string.onde_eu_parei)
    }

@Composable
fun Dica.texto(): String =
    stringArrayResource(
        when (situacao()) {
            Situacao.COMECAR -> R.array.dicas_comecar
            Situacao.PRIORIDADES -> R.array.dicas_prioridades
            Situacao.DISTRACAO -> R.array.dicas_distracao
            Situacao.IMPULSO -> R.array.dicas_impulso
            Situacao.ROTINA -> R.array.dicas_rotina
            Situacao.TEMPO -> R.array.dicas_tempo
            Situacao.PAUSA -> R.array.dicas_pausa
            Situacao.NOITE -> R.array.dicas_noite
            Situacao.RETOMADA -> R.array.dicas_retomada
        }
    )[numero()]

@Composable
fun Caminho.nome(): String =
    t(
        when (this) {
            Caminho.COMPRAR -> R.string.caminho_comprar
            Caminho.GASTAR_MAIS -> R.string.caminho_gastar_mais
            Caminho.AGIR_POR_EMOCAO -> R.string.caminho_agir_por_emocao
            Caminho.REVER_COMBINADO -> R.string.caminho_rever_combinado
        }
    )

@Composable
fun Caminho.orientacao(): String =
    t(
        when (this) {
            Caminho.COMPRAR -> R.string.caminho_comprar_orientacao
            Caminho.GASTAR_MAIS -> R.string.caminho_gastar_mais_orientacao
            Caminho.AGIR_POR_EMOCAO -> R.string.caminho_agir_por_emocao_orientacao
            Caminho.REVER_COMBINADO -> R.string.caminho_rever_combinado_orientacao
        }
    )

@Composable
fun Caminho.pergunta(numero: Int): String =
    stringArrayResource(
        when (this) {
            Caminho.COMPRAR -> R.array.caminho_comprar_perguntas
            Caminho.GASTAR_MAIS -> R.array.caminho_gastar_mais_perguntas
            Caminho.AGIR_POR_EMOCAO -> R.array.caminho_agir_por_emocao_perguntas
            Caminho.REVER_COMBINADO -> R.array.caminho_rever_combinado_perguntas
        }
    )[numero]
