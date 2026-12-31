package com.fksoftwares.focaai.domain.decisao;

/** Em que ponto está uma decisão. A ordem é a de quem aparece primeiro em Hoje. */
public enum Fase {
  FIM_DA_ESPERA,
  VALEU_A_PENA,
  EM_ESPERA,
  GUARDADA;

  /** Há algo para a pessoa responder. */
  public boolean pergunta() {
    return this == FIM_DA_ESPERA || this == VALEU_A_PENA;
  }
}
