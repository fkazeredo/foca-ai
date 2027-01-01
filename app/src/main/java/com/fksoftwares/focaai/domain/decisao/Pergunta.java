package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.List;

/** Uma pergunta com respostas prontas. Responder é um toque. */
public enum Pergunta {
  COMO_ESTOU(
      Alternativa.BEM,
      Alternativa.CANSACO,
      Alternativa.RAIVA,
      Alternativa.EMPOLGACAO,
      Alternativa.NAO_ESTOU_BEM),
  DESDE_QUANDO(Alternativa.DESCOBRI_HOJE, Alternativa.HA_DIAS, Alternativa.HA_SEMANAS),
  JA_TENHO(Alternativa.TENHO_E_FUNCIONA, Alternativa.TENHO_E_NAO_ATENDE, Alternativa.NAO_TENHO),
  SE_ESPERAR(
      Alternativa.ESPERAR_NAO_MUDA, Alternativa.ACABA_A_PROMOCAO, Alternativa.ESPERAR_PREJUDICA),
  PRECO_CHEIO(Alternativa.PAGARIA_O_CHEIO, Alternativa.SO_NA_PROMOCAO),
  DE_ONDE_SAI(Alternativa.JA_SEPARADO, Alternativa.PARCELADO, Alternativa.FAZ_FALTA),
  VENDO_A_FATURA(Alternativa.TRANQUILO, Alternativa.ARREPENDIDO, Alternativa.NAO_SEI),
  DINHEIRO_DA_VOLTA(
      Alternativa.VOLTA_SEPARADA, Alternativa.VOLTA_NAO_SEPARADA, Alternativa.USARIA_A_VOLTA),
  JA_PASSOU_HOJE(Alternativa.PRIMEIRA_VEZ, Alternativa.JA_PASSEI),
  SE_PARAR(Alternativa.PARAR_NAO_MUDA, Alternativa.PARAR_PREJUDICA),
  AMANHA_CEDO(Alternativa.TRANQUILO, Alternativa.ARREPENDIDO, Alternativa.NAO_SEI),
  PRECISA_AGORA(Alternativa.PODE_ESPERAR, Alternativa.TEM_PRAZO),
  O_QUE_QUER(Alternativa.RESOLVER, Alternativa.DESABAFAR, Alternativa.DEVOLVER),
  OUTROS_LENDO(Alternativa.PODEM_LER, Alternativa.NAO_PODEM_LER),
  RELENDO_AMANHA(Alternativa.TRANQUILO, Alternativa.ARREPENDIDO, Alternativa.NAO_SEI),
  O_QUE_MUDOU(Alternativa.FATO_NOVO, Alternativa.SO_A_VONTADE, Alternativa.PRESSAO),
  COMO_DECIDIU(
      Alternativa.DECIDI_COM_CALMA, Alternativa.DECIDI_COM_PRESSA, Alternativa.NAO_LEMBRO),
  TEM_VOLTA(Alternativa.VOLTA_FACIL, Alternativa.VOLTA_DIFICIL, Alternativa.SEM_VOLTA),
  SE_MANTIVER(Alternativa.MANTER_NAO_MUDA, Alternativa.MANTER_PREJUDICA),
  DAQUI_A_UMA_SEMANA(Alternativa.TRANQUILO, Alternativa.ARREPENDIDO, Alternativa.NAO_SEI);

  private final List<Alternativa> alternativas;

  Pergunta(Alternativa... alternativas) {
    this.alternativas = List.of(alternativas);
  }

  public List<Alternativa> alternativas() {
    return alternativas;
  }

  public Texto texto() {
    return Texto.de(Frase.valueOf("PERGUNTA_" + name()));
  }
}
