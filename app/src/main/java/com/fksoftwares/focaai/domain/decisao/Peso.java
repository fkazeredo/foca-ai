package com.fksoftwares.focaai.domain.decisao;

/** Quanto um fato empurra a decisão. Um grave basta para dizer "não agora". */
enum Peso {
  A_FAVOR(-1),
  NEUTRO(0),
  CONTRA(1),
  GRAVE(3);

  private final int valor;

  Peso(int valor) {
    this.valor = valor;
  }

  int valor() {
    return valor;
  }

  boolean contra() {
    return valor > 0;
  }
}
