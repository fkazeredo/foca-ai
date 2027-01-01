package com.fksoftwares.focaai.domain.item;

/** Em que ponto da conversa sobre um item o app está. */
public enum Passo {
  VESPERA,
  NOTIFICACAO_ANTES,
  ALARME_ANTES,
  PREPARAR,
  SAIR,
  ABERTURA,
  FIM,
  PERGUNTA,
  INSISTENCIA,
  NA_BARRA,
  ULTIMA_CHANCE,
  DIA_SEGUINTE,
  QUANDO,
  O_QUE_PEGOU,
  AJUDA_GRANDE,
  AJUDA_COMECO,
  AJUDA_ENERGIA,
  AJUDA_DESVIO,
  AJUDA_TEMPO,
  O_QUE_FALTA,
  SO_O_ESSENCIAL,
  DEIXAR_PISTA,
  AVISAR_ATRASO,
  REMARCAR,
  NAO_LEMBRO;

  /** Vem depois da hora, para saber o que aconteceu. */
  public boolean pergunta() {
    return this == PERGUNTA
        || this == INSISTENCIA
        || this == NA_BARRA
        || this == ULTIMA_CHANCE
        || this == DIA_SEGUINTE;
  }
}
