package com.fksoftwares.focaai.domain.decisao;

/** Situação que pede uma pausa, com as perguntas que ajudam a enxergar melhor. */
public enum Caminho {
  COMPRAR(4, 2),
  GASTAR_MAIS(3, 2),
  AGIR_POR_EMOCAO(3, 1),
  REVER_COMBINADO(3, 1);

  private final int perguntas;
  private final int perguntaSobreEsperar;

  Caminho(int perguntas, int perguntaSobreEsperar) {
    this.perguntas = perguntas;
    this.perguntaSobreEsperar = perguntaSobreEsperar;
  }

  /** Quantas são. Os textos ficam nos recursos, por idioma. */
  public int perguntas() {
    return perguntas;
  }

  int perguntaSobreEsperar() {
    return perguntaSobreEsperar;
  }
}
