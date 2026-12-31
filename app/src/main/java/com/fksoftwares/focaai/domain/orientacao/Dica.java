package com.fksoftwares.focaai.domain.orientacao;

public final class Dica {
  private final Situacao situacao;
  private final String texto;

  Dica(Situacao situacao, String texto) {
    this.situacao = situacao;
    this.texto = texto;
  }

  public Situacao situacao() {
    return situacao;
  }

  public String texto() {
    return texto;
  }
}
