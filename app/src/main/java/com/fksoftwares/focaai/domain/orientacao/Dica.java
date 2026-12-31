package com.fksoftwares.focaai.domain.orientacao;

public final class Dica {
  private final Situacao situacao;
  private final int numero;

  Dica(Situacao situacao, int numero) {
    this.situacao = situacao;
    this.numero = numero;
  }

  public Situacao situacao() {
    return situacao;
  }

  public int numero() {
    return numero;
  }
}
